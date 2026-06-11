package com.lutfialvarop.glucode.ui.scan

import com.lutfialvarop.glucode.model.ScanResult
import com.lutfialvarop.glucode.data.LocalDatabase
import com.lutfialvarop.glucode.model.FoodRecord
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.forms.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.client.plugins.HttpTimeout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

// IMPORT LIBRARY DATETIME
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

// ==========================================
// DTO (DATA MODELS) UNTUK API OCR
// ==========================================
@Serializable
data class OcrResponse(val data: OcrData, val message: String, val status: String)

@Serializable
data class OcrData(
    val critical_nutrients: CriticalNutrients,
    val macro_nutrients: MacroNutrients,
    val nutrition_grade: NutritionGrade
)

@Serializable
data class CriticalNutrients(
    // PERBAIKAN: API sekarang mengirimkan "natrium_salt", BUKAN "sodium_salt"
    val natrium_salt: NutrientValue,
    val sugar: NutrientValue,
    val saturated_fat: NutrientValue? = null
)

@Serializable
data class MacroNutrients(
    val calories: NutrientValue,
    val carbohydrates: NutrientValue? = null,
    val fat: NutrientValue,
    val protein: NutrientValue? = null
)

@Serializable
data class NutrientValue(val unit: String, val value: Float)

@Serializable
data class NutritionGrade(val color_code: String, val description: String, val label: String)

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

    fun startCapture() {
        _uiState.value = _uiState.value.copy(isCapturing = true, errorMessage = null)
    }

    fun processImage(imageBytes: ByteArray) {
        _uiState.value = _uiState.value.copy(isCapturing = false, isProcessingOcr = true)

        viewModelScope.launch {
            try {
                val response: OcrResponse = httpClient.submitFormWithBinaryData(
                    url = "https://apiocr.lutfialvarop.com/api/v1/nutrition/extract",
                    formData = formData {
                        append("image", imageBytes, Headers.build {
                            append(HttpHeaders.ContentType, "image/jpeg")
                            append(HttpHeaders.ContentDisposition, "filename=\"label_scan.jpg\"")
                        })
                    }
                ).body()

                val apiData = response.data

                val recommendationText = when (apiData.nutrition_grade.label.uppercase()) {
                    "A", "B" -> "Aman"
                    "C" -> "Sedang"
                    else -> "Hindari"
                }

                val finalResult = ScanResult(
                    calories = apiData.macro_nutrients.calories.value.toInt(),
                    sugarGrams = apiData.critical_nutrients.sugar.value,
                    // PERBAIKAN: Mengambil data dari natrium_salt
                    natriumMg = apiData.critical_nutrients.natrium_salt.value,
                    fatGrams = apiData.macro_nutrients.fat.value,
                    recommendation = recommendationText,
                    grade = apiData.nutrition_grade.label,
                    details = apiData.nutrition_grade.description
                )

                _uiState.value = _uiState.value.copy(
                    isProcessingOcr = false,
                    showResultSheet = true,
                    scanResult = finalResult
                )
            } catch (e: Exception) {
                // Jika terjadi error (misal field API tidak cocok atau internet putus),
                // state akan dikembalikan dan UI tidak akan menampilkan pop-up hasil
                e.printStackTrace()
                _uiState.value = _uiState.value.copy(
                    isProcessingOcr = false,
                    errorMessage = "Gagal memproses gambar dari server."
                )
            }
        }
    }

    fun dismissSheet() {
        _uiState.value = _uiState.value.copy(showResultSheet = false, isProcessingOcr = false, isCapturing = false)
    }

    // ==========================================
    // FUNGSI SIMPAN KE DATABASE LOKAL (DINAMIS)
    // ==========================================
    fun saveToHistory(foodName: String) {
        val currentResult = _uiState.value.scanResult

        if (currentResult != null) {
            // Kalkulasi Waktu Real-Time
            val now = kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
            val monthNames = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")

            val todayDateString = "${now.dayOfMonth} ${monthNames[now.monthNumber - 1]} ${now.year}"
            val currentTimeString = "${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}"

            val newFood = FoodRecord(
                id = Random.nextLong(0, Long.MAX_VALUE).toString(),
                name = foodName.ifEmpty { "Hasil Pemindaian" },
                calories = currentResult.calories,
                fatGrams = currentResult.fatGrams,
                sugarGrams = currentResult.sugarGrams,
                natriumMg = currentResult.natriumMg,
                date = todayDateString,       // Waktu dinamis
                time = currentTimeString,     // Waktu dinamis
                isFavorite = false
            )
            LocalDatabase.addFood(newFood)
        }
        dismissSheet()
    }
}