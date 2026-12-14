package com.lutfialvarop.glucode.ui.chatbot

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.HttpRequestRetry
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
import com.lutfialvarop.glucode.utils.Secrets

// ==========================================
// DTO UNTUK QWEN CHAT API (DashScope)
// ==========================================
@Serializable
data class QwenChatRequest(
    val model: String,
    val messages: List<QwenMessage>,
    val temperature: Float = 0.7f // Sedikit kreativitas untuk percakapan
)

@Serializable
data class QwenMessage(
    val role: String,
    val content: String
)

@Serializable
data class QwenChatResponse(
    val choices: List<QwenChoice>? = null
)

@Serializable
data class QwenChoice(
    val message: QwenMessage
)

// ==========================================
// MODEL INTERNAL UNTUK UI
// ==========================================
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

    // Ktor HTTP Client dengan pengaman TimeOut & Auto-Retry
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
        install(HttpRequestRetry) {
            retryOnServerErrors(maxRetries = 3)
            retryOnException(maxRetries = 3, retryOnTimeout = true)
            exponentialDelay()
        }
    }

    // GANTI DENGAN API KEY QWEN / DASHSCOPE KAMU
    private val QWEN_API_KEY = Secrets.QWEN_API_KEY

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return

        // 1. Tampilkan pesan user di UI seketika
        val currentList = _messages.value.toMutableList()
        currentList.add(ChatBubbleMessage(text = userText, isUser = true))
        _messages.value = currentList

        _isLoading.value = true

        viewModelScope.launch {
            try {
                // 2. Susun Riwayat Chat untuk dikirim ke Qwen agar AI ingat konteks
                val qwenMessages = mutableListOf<QwenMessage>()

                // --- Instruksi Sistem (Karakteristik AI) ---
                qwenMessages.add(
                    QwenMessage(
                        role = "system",
                        content = "Anda adalah GluCode AI, asisten ahli gizi dan kesehatan berbahasa Indonesia. Jawablah dengan ramah, mudah dipahami, ringkas, dan berbasis fakta medis/gizi."
                    )
                )

                // --- Masukkan semua riwayat chat dari layar ---
                _messages.value.forEach { msg ->
                    val role = if (msg.isUser) "user" else "assistant"
                    qwenMessages.add(QwenMessage(role = role, content = msg.text))
                }

                // 3. Tembak API Qwen (Text Chat)
                val response: QwenChatResponse = httpClient.post("https://ws-kxb3u697y06t2udi.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1/chat/completions") {
                    header("Authorization", "Bearer $QWEN_API_KEY")
                    contentType(ContentType.Application.Json)
                    setBody(
                        QwenChatRequest(
                            model = "qwen4-max", // Pakai qwen-turbo untuk chat standar yang cepat
                            messages = qwenMessages
                        )
                    )
                }.body()

                // 4. Ambil teks jawaban Qwen
                val botReplyText = response.choices?.firstOrNull()?.message?.content
                    ?: "Maaf, saya sedang bingung memproses pertanyaan Anda."

                // 5. Tambahkan teks jawaban bot ke layar
                val updatedList = _messages.value.toMutableList()
                updatedList.add(ChatBubbleMessage(text = botReplyText, isUser = false))
                _messages.value = updatedList

            } catch (e: Exception) {
                e.printStackTrace()
                // Pesan error jika jaringan terputus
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