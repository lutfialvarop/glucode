package com.lutfialvarop.glucode.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lutfialvarop.glucode.theme.BackgroundLight
import com.lutfialvarop.glucode.theme.GreenPrimary
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownTypography
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// ==========================================
// DTO (DATA MODELS)
// ==========================================
@Serializable
data class PrivacyPolicyResponse(
    val status: String = "",
    val message: String = "",
    val data: PrivacyPolicyData? = null
)

@Serializable
data class PrivacyPolicyData(
    val content: String = ""
)

@Composable
fun OnboardingScreen(onAgreeClicked: () -> Unit) {
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 3 }) // 3 Halaman Onboarding

    // State untuk Pre-fetching Data
    var privacyPolicyText by remember { mutableStateOf("Mengambil data...") }
    var isLoading by remember { mutableStateOf(true) }

    val httpClient = remember {
        HttpClient {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
    }

    // PRE-FETCHING: Tarik data SATU KALI saat layar pertama kali dibuka
    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                val response: PrivacyPolicyResponse = httpClient
                    .get("https://apiocr.lutfialvarop.com/privacy_policy")
                    .body()

                if (response.status == "success") {
                    privacyPolicyText = response.data!!.content
                } else {
                    privacyPolicyText = "**Gagal memuat Privacy Policy.**\n\n${response.message}"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                privacyPolicyText = "**Koneksi Gagal.**\n\nPastikan Anda terhubung ke internet."
            } finally {
                isLoading = false
            }
        }
    }

    // Tampilan Utama Pager
    Column(
        modifier = Modifier.fillMaxSize().background(BackgroundLight)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            userScrollEnabled = false // Matikan swipe manual agar harus pencet tombol
        ) { page ->
            when (page) {
                0 -> IntroPageOne(
                    onNext = { coroutineScope.launch { pagerState.animateScrollToPage(1) } }
                )
                1 -> IntroPageTwo(
                    onNext = { coroutineScope.launch { pagerState.animateScrollToPage(2) } }
                )
                2 -> PrivacyPolicyPage(
                    text = privacyPolicyText,
                    isLoading = isLoading,
                    onAgree = onAgreeClicked
                )
            }
        }

        // Indikator Titik Halaman (Dots Indicator)
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(3) { iteration ->
                val color = if (pagerState.currentPage == iteration) GreenPrimary else Color.LightGray
                val width = if (pagerState.currentPage == iteration) 24.dp else 12.dp
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(10.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
    }
}

// ==========================================
// HALAMAN 1: PERKENALAN
// ==========================================
@Composable
fun IntroPageOne(onNext: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Tempatkan Logo App Kamu Di Sini (Bisa pakai Icon sementara)
        Box(
            modifier = Modifier.size(120.dp).background(GreenPrimary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("GLU", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 28.sp)
        }
        Spacer(modifier = Modifier.height(48.dp))
        Text("Selamat Datang di GluCode", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = GreenPrimary, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "GluCode hadir sebagai asisten cerdas untuk membantu Anda memantau nutrisi harian dengan mudah dan praktis.",
            fontSize = 16.sp, color = Color.Gray, textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(48.dp))
        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text("Mulai", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

// ==========================================
// HALAMAN 2: FITUR UNGGULAN
// ==========================================
@Composable
fun IntroPageTwo(onNext: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(120.dp).background(Color(0xFFE8F8F5), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(64.dp))
        }
        Spacer(modifier = Modifier.height(48.dp))
        Text("Pindai Label & Tanya AI", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = GreenPrimary, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Gunakan kamera untuk memindai label makanan, dan dapatkan analisis gizi secara instan bersama asisten Chatbot AI kami.",
            fontSize = 16.sp, color = Color.Gray, textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(48.dp))
        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text("Selanjutnya", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White)
        }
    }
}

// ==========================================
// HALAMAN 3: PRIVACY POLICY
// ==========================================
@Composable
fun PrivacyPolicyPage(text: String, isLoading: Boolean, onAgree: () -> Unit) {
    val scrollState = rememberScrollState()

    // PERBAIKAN BUG: Masukkan 'isLoading' ke dalam remember()
    // agar logika dievaluasi ulang saat API selesai memuat.
    val canAgree by remember(isLoading) {
        derivedStateOf {
            if (isLoading) {
                false // Jangan aktif kalau masih loading
            } else if (scrollState.maxValue == 0) {
                true // Aktif otomatis jika teks pendek & tidak ada scrollbar
            } else {
                !scrollState.canScrollForward // true jika mentok bawah, false jika naik lagi
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Kebijakan Privasi", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = GreenPrimary, modifier = Modifier.padding(top = 16.dp, bottom = 16.dp))

        Card(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = if (isLoading) Alignment.Center else Alignment.TopStart
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = GreenPrimary)
                } else {
                    Column(modifier = Modifier.verticalScroll(scrollState)) {
                        Markdown(
                            content = text,
                            typography = markdownTypography(
                                h1 = MaterialTheme.typography.headlineLarge,
                                h2 = MaterialTheme.typography.headlineMedium,
                                h3 = MaterialTheme.typography.headlineSmall,
                                h4 = MaterialTheme.typography.titleLarge,
                                h5 = MaterialTheme.typography.titleMedium,
                                h6 = MaterialTheme.typography.titleSmall,
                                text = MaterialTheme.typography.bodyMedium,
                                code = MaterialTheme.typography.bodySmall
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onAgree,
            enabled = canAgree,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = GreenPrimary,
                disabledContainerColor = Color.LightGray
            ),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text(
                text = if (canAgree) "Saya Setuju & Lanjutkan" else "Scroll ke bawah...",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}