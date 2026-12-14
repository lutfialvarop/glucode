package com.lutfialvarop.glucode.ui.scan

import com.lutfialvarop.glucode.data.LocalDatabase
import com.lutfialvarop.glucode.model.FoodRecord
import com.lutfialvarop.glucode.model.ScanResult
import com.lutfialvarop.glucode.utils.Secrets
import io.ktor.client.*
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readUTF8Line
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.random.Random

// ==========================================
// DTO UNTUK QWEN OMNI MULTIMODAL API
// ==========================================
@Serializable
data class QwenOmniRequest(
    val model: String,
    val messages: List<QwenVlMessage>,
    val modalities: List<String> = listOf("text"),
    val stream: Boolean = true,
    val temperature: Float = 0.2f
)

@Serializable
data class QwenVlMessage(
    val role: String,
    val content: List<QwenVlContent>
)

@Serializable
data class QwenVlContent(
    val type: String,
    val text: String? = null,
    val image_url: QwenVlImageUrl? = null
)

@Serializable
data class QwenVlImageUrl(
    val url: String
)

@Serializable
data class QwenOmniStreamChunk(
    val choices: List<QwenOmniStreamChoice>? = null
)

@Serializable
data class QwenOmniStreamChoice(
    val delta: QwenOmniDelta? = null,
    val message: QwenVlMessageResponse? = null
)

@Serializable
data class QwenOmniDelta(
    val role: String? = null,
    val content: String? = null
)

@Serializable
data class QwenVlResponse(
    val choices: List<QwenVlChoice>? = null
)

@Serializable
data class QwenVlChoice(
    val message: QwenVlMessageResponse
)

@Serializable
data class QwenVlMessageResponse(
    val role: String? = null,
    val content: String? = null
)

@Serializable
data class QwenParsedNutrition(
    val kalori: Float = 0f,
    val gula: Float = 0f,
    val natrium: Float = 0f,
    val lemak: Float = 0f,
    val grade: String = "?",
    val rekomendasi: String = "-",
    val detail: String = "Tidak ada detail"
)

// ==========================================
// VIEWMODEL STATE
// ==========================================
data class DashboardUiState(
    val isCapturing: Boolean = false,
    val isProcessingOcr: Boolean = false,
    val showResultSheet: Boolean = false,
    val scanResult: ScanResult? = null,
    val errorMessage: String? = null
)

class DashboardViewModel {
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val viewModelScope = CoroutineScope(Dispatchers.Main)

    // encodeDefaults = true wajib aktif agar stream = true dan modalities terkirim ke server
    private val jsonConfiguration = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val httpClient = HttpClient {
        install(ContentNegotiation) {
            json(jsonConfiguration)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 120000L
            connectTimeoutMillis = 120000L
            socketTimeoutMillis = 120000L
        }
    }

    private val qwenApiKey = Secrets.QWEN_API_KEY

    fun startCapture() {
        _uiState.value = _uiState.value.copy(isCapturing = true, errorMessage = null)
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun processImage(imageBytes: ByteArray) {
        _uiState.value = _uiState.value.copy(
            isCapturing = false,
            isProcessingOcr = true,
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                // 1. Konversi gambar ke Base64 murni
                val rawBase64 = Base64.Default.encode(imageBytes)
                val cleanBase64 = rawBase64.replace("\n", "").replace("\r", "").trim()
                val imageDataUri = "data:image/jpeg;base64,$cleanBase64"

                // 2. Prompt instruksi JSON gizi
                val readmePrompt = """
                    Anda adalah sistem OCR Gizi pintar sekaligus ahli gizi profesional. Periksa gambar tabel informasi nilai gizi ini.
                    Ekstrak nilainya dan kembalikan HASILNYA HANYA berupa JSON murni tanpa format markdown (```json) atau teks pengantar apa pun.
                    
                    Format JSON wajib seperti ini:
                    {
                      "kalori": 250,
                      "gula": 5.2,
                      "natrium": 120.0,
                      "lemak": 8.0,
                      "grade": "C",
                      "rekomendasi": "Sedang",
                      "detail": "Berikan ulasan singkat kandungan gizi produk ini beserta saran konsumsinya. Berikan juga rekomendasi makanan alternatif lain yang lebih sehat sebagai pengganti produk ini. Di akhir kalimat, wajib sertakan sumber referensi kesehatan dengan format tegas 'Sumber: [Nama Lembaga]' (misal: Sumber: Kemenkes RI atau Sumber: WHO). Maksimal keseluruhan 3-4 kalimat."
                    }
                    
                    Ketentuan rekomendasi berdasarkan grade: Jika Grade A/B isi "Aman", jika C isi "Sedang", jika D/E/F isi "Hindari". Jika gambar tidak terbaca atau bukan tabel informasi nilai gizi, isi semua nilai angka gizi dengan 0.
                """.trimIndent()

                // 3. Request Streaming ke Qwen3.8-Omni-Flash
                val apiUrl = "https://ws-kxb3u697y06t2udi.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1/chat/completions"
                val rawLines = mutableListOf<String>()
                val streamBuilder = StringBuilder()

                httpClient.preparePost(apiUrl) {
                    header("Authorization", "Bearer $qwenApiKey")
                    contentType(ContentType.Application.Json)
                    setBody(
                        QwenOmniRequest(
                            model = "qwen3.8-omni-flash",
                            modalities = listOf("text"),
                            stream = true,
                            messages = listOf(
                                QwenVlMessage(
                                    role = "user",
                                    content = listOf(
                                        QwenVlContent(type = "text", text = readmePrompt),
                                        QwenVlContent(type = "image_url", image_url = QwenVlImageUrl(url = imageDataUri))
                                    )
                                )
                            )
                        )
                    )
                }.execute { httpResponse ->
                    if (!httpResponse.status.isSuccess()) {
                        val errBody = httpResponse.bodyAsText()
                        throw Exception("HTTP ${httpResponse.status.value}: $errBody")
                    }

                    val channel: ByteReadChannel = httpResponse.bodyAsChannel()
                    while (!channel.isClosedForRead) {
                        val line = channel.readUTF8Line() ?: break
                        val trimmed = line.trim()
                        if (trimmed.isEmpty()) continue
                        rawLines.add(trimmed)

                        if (trimmed.startsWith("data:")) {
                            val payload = trimmed.removePrefix("data:").trim()
                            if (payload != "[DONE]" && payload.isNotEmpty()) {
                                val chunk = jsonConfiguration.decodeFromString<QwenOmniStreamChunk>(payload)
                                val contentPart = chunk.choices?.firstOrNull()?.delta?.content
                                    ?: chunk.choices?.firstOrNull()?.message?.content
                                if (contentPart != null) {
                                    streamBuilder.append(contentPart)
                                }
                            }
                        }
                    }
                }

                // 4. Gabungkan hasil stream atau fallback ke JSON standar
                val rawJsonText = if (streamBuilder.isNotEmpty()) {
                    streamBuilder.toString()
                } else {
                    val fullBody = rawLines.joinToString("\n")
                    val fallbackResponse = jsonConfiguration.decodeFromString<QwenVlResponse>(fullBody)
                    fallbackResponse.choices?.firstOrNull()?.message?.content ?: ""
                }

                if (rawJsonText.isBlank()) {
                    throw Exception("Respons AI Kosong. Raw: ${rawLines.joinToString(" ").take(200)}")
                }

                val startIndex = rawJsonText.indexOf('{')
                val endIndex = rawJsonText.lastIndexOf('}')

                if (startIndex == -1 || endIndex == -1) {
                    throw Exception("Bukan JSON: $rawJsonText")
                }

                val cleanJsonText = rawJsonText.substring(startIndex, endIndex + 1)

                // 5. Deserialisasi JSON ke Objek Kotlin
                val parsedNutrition = jsonConfiguration.decodeFromString<QwenParsedNutrition>(cleanJsonText)

                // 6. Satukan ke model ScanResult
                val finalResult = ScanResult(
                    calories = parsedNutrition.kalori.toInt(),
                    sugarGrams = parsedNutrition.gula,
                    natriumMg = parsedNutrition.natrium,
                    fatGrams = parsedNutrition.lemak,
                    recommendation = parsedNutrition.rekomendasi,
                    grade = parsedNutrition.grade.uppercase(),
                    details = parsedNutrition.detail
                )

                _uiState.value = _uiState.value.copy(
                    isProcessingOcr = false,
                    showResultSheet = true,
                    scanResult = finalResult
                )

            } catch (e: Exception) {
                e.printStackTrace()
                val alasanError = e.message ?: "Unknown Error"
                _uiState.value = _uiState.value.copy(
                    isProcessingOcr = false,
                    showResultSheet = false,
                    errorMessage = "Gagal memproses gambar AI.\nError: $alasanError"
                )
            }
        }
    }

    fun dismissSheet() {
        _uiState.value = _uiState.value.copy(
            showResultSheet = false,
            isProcessingOcr = false,
            isCapturing = false,
            errorMessage = null
        )
    }

    fun saveToHistory(foodName: String) {
        val currentResult = _uiState.value.scanResult

        if (currentResult != null) {
            val now = kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
            val monthNames = listOf(
                "Januari", "Februari", "Maret", "April", "Mei", "Juni",
                "Juli", "Agustus", "September", "Oktober", "November", "Desember"
            )

            val todayDateString = "${now.date.dayOfMonth} ${monthNames[now.date.monthNumber - 1]} ${now.date.year}"
            val currentTimeString = "${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}"

            val newFood = FoodRecord(
                id = Random.nextLong(0, Long.MAX_VALUE).toString(),
                name = foodName.ifEmpty { "Hasil Pemindaian" },
                calories = currentResult.calories,
                fatGrams = currentResult.fatGrams,
                sugarGrams = currentResult.sugarGrams,
                natriumMg = currentResult.natriumMg,
                date = todayDateString,
                time = currentTimeString,
                isFavorite = false
            )
            LocalDatabase.addFood(newFood)
        }
        dismissSheet()
    }
}