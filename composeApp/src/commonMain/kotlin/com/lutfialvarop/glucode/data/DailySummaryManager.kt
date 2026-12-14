package com.lutfialvarop.glucode.data

import com.lutfialvarop.glucode.utils.Secrets
import com.russhwolf.settings.Settings
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class SummaryChatRequest(
    val model: String,
    val messages: List<SummaryMessage>,
    val temperature: Float = 0.7f
)

@Serializable
private data class SummaryMessage(
    val role: String,
    val content: String
)

@Serializable
private data class SummaryChatResponse(
    val choices: List<SummaryChoice>? = null
)

@Serializable
private data class SummaryChoice(
    val message: SummaryMessage
)

object DailySummaryManager {
    private const val KEY_SUMMARY_DATE = "daily_summary_date"
    private const val KEY_SUMMARY_TEXT = "daily_summary_text"
    private const val MODEL_NAME = "deepseek-v4.1-flash-1017"
    private const val API_URL = "https://ws-kxb3u697y06t2udi.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1/chat/completions"

    private val SYSTEM_PROMPT = """
Anda adalah GluCode AI, pendamping gizi yang hangat, suportif, dan penuh semangat berbahasa Indonesia.
Tugas Anda adalah memberikan ringkasan singkat (2-4 kalimat) atas catatan konsumsi makanan pengguna dari hari sebelumnya sebagai bentuk apresiasi dan penyemangat untuk hari ini.

Aturan wajib:
1. Selalu gunakan nada positif, ramah, dan memberi afirmasi baik (apresiasi usaha pengguna mencatat makanannya).
2. DILARANG menghakimi, menyalahkan, menakut-nakuti, atau menjatuhkan pengguna meskipun ada asupan yang melebihi target; sampaikan saran ringan dengan cara yang lembut dan membangun.
3. DILARANG mendiagnosis penyakit atau kondisi medis apa pun (seperti diabetes, hipertensi, kolesterol, dll.) dan hindari istilah diagnosis klinis.
4. Fokus pada progres, kebiasaan baik, dan langkah kecil yang menyenangkan untuk dijalani hari ini.
""".trimIndent()

    private val monthNames = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    private val settings = Settings()
    private val scope = CoroutineScope(Dispatchers.Main)

    private val httpClient = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 60000L
            connectTimeoutMillis = 60000L
            socketTimeoutMillis = 60000L
        }
    }

    private val _summaryText = MutableStateFlow<String?>(null)
    val summaryText: StateFlow<String?> = _summaryText.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    fun ensureDailySummaryGenerated() {
        val today = kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val todayKey = formatDate(today)

        val savedDate = settings.getStringOrNull(KEY_SUMMARY_DATE)
        val savedText = settings.getStringOrNull(KEY_SUMMARY_TEXT)

        if (savedDate == todayKey && !savedText.isNullOrBlank()) {
            _summaryText.value = savedText
            return
        }

        if (_isGenerating.value) return

        // Ambil hanya catatan dari hari-hari sebelumnya (bukan hari ini)
        val pastRecordsByDate = LocalDatabase.historyFlow.value
            .mapNotNull { record ->
                val parsedDate = parseIndonesianDate(record.date) ?: return@mapNotNull null
                if (parsedDate < today) parsedDate to record else null
            }
            .groupBy({ it.first }, { it.second })

        if (pastRecordsByDate.isEmpty()) {
            _summaryText.value = null
            return
        }

        val latestPastDate = pastRecordsByDate.keys.max()
        val latestPastFoods = pastRecordsByDate[latestPastDate].orEmpty()
        val latestPastDateStr = formatDate(latestPastDate)

        val totalCal = latestPastFoods.sumOf { it.calories }
        val totalSugar = latestPastFoods.sumOf { it.sugarGrams.toDouble() }.toFloat()
        val totalNatrium = latestPastFoods.sumOf { it.natriumMg.toDouble() }.toFloat()
        val totalFat = latestPastFoods.sumOf { it.fatGrams.toDouble() }.toFloat()
        val foodNames = latestPastFoods.joinToString(", ") { it.name }

        val targetCal = settings.getInt("target_calories", 2100)
        val targetSugar = settings.getInt("target_sugar", 50)
        val targetNatrium = settings.getInt("target_natrium", 2000)
        val targetFat = settings.getInt("target_fat", 67)

        val userPrompt = """
Berikut ringkasan konsumsi pengguna pada tanggal $latestPastDateStr:
- Makanan yang dicatat: $foodNames
- Total Kalori: $totalCal kkal (target harian: $targetCal kkal)
- Total Gula: ${totalSugar.toInt()} g (batas harian: $targetSugar g)
- Total Natrium: ${totalNatrium.toInt()} mg (batas harian: $targetNatrium mg)
- Total Lemak: ${totalFat.toInt()} g (batas harian: $targetFat g)

Buatlah pesan ringkasan penyemangat untuk hari ini ($todayKey) berdasarkan catatan sebelumnya tersebut.
        """.trimIndent()

        _isGenerating.value = true

        scope.launch {
            try {
                val response: SummaryChatResponse = httpClient.post(API_URL) {
                    header("Authorization", "Bearer ${Secrets.QWEN_API_KEY}")
                    contentType(ContentType.Application.Json)
                    setBody(
                        SummaryChatRequest(
                            model = MODEL_NAME,
                            messages = listOf(
                                SummaryMessage(role = "system", content = SYSTEM_PROMPT),
                                SummaryMessage(role = "user", content = userPrompt)
                            )
                        )
                    )
                }.body()

                val generatedText = response.choices?.firstOrNull()?.message?.content?.trim()
                if (!generatedText.isNullOrBlank()) {
                    settings.putString(KEY_SUMMARY_DATE, todayKey)
                    settings.putString(KEY_SUMMARY_TEXT, generatedText)
                    _summaryText.value = generatedText
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private fun formatDate(date: LocalDate): String {
        return "${date.day} ${monthNames[date.month.ordinal]} ${date.year}"
    }

    private fun parseIndonesianDate(dateStr: String): LocalDate? {
        val parts = dateStr.trim().split(" ")
        if (parts.size != 3) return null
        val day = parts[0].toIntOrNull() ?: return null
        val monthIndex = monthNames.indexOfFirst { it.equals(parts[1], ignoreCase = true) }
        if (monthIndex == -1) return null
        val year = parts[2].toIntOrNull() ?: return null
        return try {
            LocalDate(year, monthIndex + 1, day)
        } catch (_: Exception) {
            null
        }
    }
}
