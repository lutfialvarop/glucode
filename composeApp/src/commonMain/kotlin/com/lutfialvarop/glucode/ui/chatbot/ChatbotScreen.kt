package com.lutfialvarop.glucode.ui.chatbot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lutfialvarop.glucode.theme.BackgroundLight
import com.lutfialvarop.glucode.theme.GrayChatBubble
import com.lutfialvarop.glucode.theme.GreenPrimary
import com.lutfialvarop.glucode.ui.components.HeaderComponent
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatbotScreen() {
    var textInput by remember { mutableStateOf("") }

    // 1. Inisialisasi ViewModel (Sama seperti di ScanScreen)
    val viewModel = remember { ChatbotViewModel() }
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    // State untuk mengatur auto-scroll
    val listState = rememberLazyListState()

    // 2. Auto-scroll ke pesan paling bawah setiap kali jumlah pesan bertambah
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(BackgroundLight)) {
        HeaderComponent() // Jika error minta parameter onProfileClick, tambahkan saja

        LazyColumn(
            state = listState, // Memasang state scroll
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)
        ) {
            // 3. Menggunakan data asli dari API (bukan dummy)
            items(messages) { chat ->
                ChatBubble(chat)
                Spacer(modifier = Modifier.height(12.dp))
            }

            // 4. Menampilkan tulisan "AI is typing..." saat nunggu balasan server
            if (isLoading) {
                item {
                    Text(
                        text = "GluCode AI sedang mengetik...",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(start = 48.dp, top = 4.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .background(Color.White, RoundedCornerShape(24.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = { Text("Tanya seputar gizi...") },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
            IconButton(
                onClick = {
                    // 5. Kirim pesan ke API & kosongkan input text
                    if (textInput.isNotBlank()) {
                        viewModel.sendMessage(textInput)
                        textInput = ""
                    }
                },
                modifier = Modifier.background(GreenPrimary, CircleShape)
            ) {
                Icon(Icons.Default.Send, contentDescription = "Kirim", tint = Color.White)
            }
        }
    }
}

// Komponen ChatBubble disesuaikan dengan parameter 'ChatBubbleMessage' dari ViewModel
@Composable
fun ChatBubble(chat: ChatBubbleMessage) {
    // Karena di ViewModel kita pakai "isUser", logika bot-nya dibalik (!chat.isUser)
    val isFromBot = !chat.isUser

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isFromBot) Arrangement.Start else Arrangement.End
    ) {
        if (isFromBot) {
            // Lingkaran hitam sebagai avatar Bot
            Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.Black))
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .clip(RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isFromBot) 4.dp else 16.dp,
                    bottomEnd = if (isFromBot) 16.dp else 4.dp
                ))
                .background(if (isFromBot) GrayChatBubble else GreenPrimary)
                .padding(16.dp)
        ) {
            if (isFromBot) {
                // RENDERER MARKDOWN UNTUK PESAN AI
                Markdown(
                    content = chat.text,
                    colors = markdownColor(
                        text = Color.Black // Memastikan teks bot berwarna hitam di atas background abu-abu
                    )
                )
            } else {
                // TEKS BIASA UNTUK PESAN USER
                Text(
                    text = chat.text,
                    color = Color.White,
                    fontSize = 14.sp
                )
            }
        }
    }
}