package com.lutfialvarop.glucode.ui.chatbot

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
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

// ==========================================
// DTO (DATA MODELS) SEUAI RESPONSE API USER
// ==========================================
@Serializable
data class ChatRequest(
    val message: String
)

@Serializable
data class ChatResponse(
    val user_message: String,
    val bot_response: String,
    val food_detected: String? = null
    // Catatan: nutrition_data diabaikan dulu menggunakan ignoreUnknownKeys = true
)

// Model internal untuk merender bubble chat di UI Compose
data class ChatBubbleMessage(
    val text: String,
    val isUser: Boolean
)

class ChatbotViewModel {
    private val _messages = MutableStateFlow<List<ChatBubbleMessage>>(
        listOf(
            ChatBubbleMessage(
                text = "Halo! Saya adalah GluCode AI, asisten nutrisi Anda. Ada yang ingin ditanyakan?",
                isUser = false
            )
        )
    )
    val messages: StateFlow<List<ChatBubbleMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val viewModelScope = CoroutineScope(Dispatchers.Main)

    // HTTP Client otomatis mendeteksi OkHttp (Android) atau Darwin (iOS) setelah di-sync
    private val httpClient = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }

        // --- TAMBAHKAN BLOK HTTPTIMEOUT INI ---
        install(HttpTimeout) {
            requestTimeoutMillis = 60000L // Waktu maksimal tunggu respons (60 detik)
            connectTimeoutMillis = 60000L // Waktu maksimal untuk terhubung
            socketTimeoutMillis = 60000L  // Waktu maksimal baca/tulis data
        }
    }

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return

        // 1. Tampilkan bubble chat pesan user seketika di UI
        val currentList = _messages.value.toMutableList()
        currentList.add(ChatBubbleMessage(text = userText, isUser = true))
        _messages.value = currentList

        _isLoading.value = true

        viewModelScope.launch {
            try {
                // 2. Post payload body { message: "..." } ke API Chatbot
                val response: ChatResponse = httpClient.post("https://apichatbot.lutfialvarop.com/chat") {
                    contentType(ContentType.Application.Json)
                    setBody(ChatRequest(message = userText))
                }.body()

                // 3. Tambahkan teks jawaban bot dari server ke layar
                val updatedList = _messages.value.toMutableList()
                updatedList.add(ChatBubbleMessage(text = response.bot_response, isUser = false))
                _messages.value = updatedList

            } catch (e: Exception) {
                e.printStackTrace()
                // Tampilkan pesan error ramah pengguna jika jaringan terputus
                val errorList = _messages.value.toMutableList()
                errorList.add(
                    ChatBubbleMessage(
                        text = "Gagal terhubung ke server GluCode AI. Silakan periksa koneksi internet Anda.",
                        isUser = false
                    )
                )
                _messages.value = errorList
            } finally {
                _isLoading.value = false
            }
        }
    }
}