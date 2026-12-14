package com.lutfialvarop.glucode.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lutfialvarop.glucode.SystemBackHandler
import com.lutfialvarop.glucode.theme.*
import com.lutfialvarop.glucode.ui.components.DetailHeader
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownTypography
import glucode.composeapp.generated.resources.Res

@Composable
fun ProfileScreen(onBackClick: () -> Unit) {
    // STATE: Untuk menampilkan Pop-up Konfirmasi Log Out
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }

    if (showPrivacyPolicy) {
        SystemBackHandler { showPrivacyPolicy = false }
        ReadOnlyPrivacyPolicyScreen(onBackClick = { showPrivacyPolicy = false })
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        DetailHeader(
            title = "Account & Settings",
            onBackClick = onBackClick,
            backgroundColor = GreenPrimary
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            // 1. Card Profil User
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text("John Doe", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                        Text("johndoe@mail.com", fontSize = 14.sp, color = TextDarkGray)
                        Text("+628248591278", fontSize = 12.sp, color = TextGray)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 2. Card Menu Utama
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    ProfileMenuItem(icon = Icons.Outlined.Settings, label = "Settings", onClick = {})
                    HorizontalDivider(color = DividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                    ProfileMenuItem(icon = Icons.Outlined.PersonOutline, label = "Support", onClick = {})
                    HorizontalDivider(color = DividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                    ProfileMenuItem(icon = Icons.Outlined.Lock, label = "Privacy", onClick = { showPrivacyPolicy = true })
                    HorizontalDivider(color = DividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                    ProfileMenuItem(icon = Icons.Outlined.ChatBubbleOutline, label = "Feedback", onClick = {})
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 3. Card Log Out (Warna Berbeda & Mencolok)
            Card(
                colors = CardDefaults.cardColors(containerColor = RedSugar), // <-- Background Merah
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp), // Sedikit lebih timbul
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            // Munculkan Pop-up Konfirmasi
                            showLogoutDialog = true
                        }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center, // Posisi di tengah
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Log out", tint = Color.White)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Log out", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // ==========================================
    // POP-UP KONFIRMASI LOG OUT
    // ==========================================
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = Color.White,
            title = {
                Text(text = "Log Out", fontWeight = FontWeight.Bold, color = Color.Black)
            },
            text = {
                Text(text = "Are you sure you want to log out of your account?", color = TextDarkGray, fontSize = 16.sp)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        // TODO: Implementasi logika hapus session / pindah ke Login Screen
                        showLogoutDialog = false
                    }
                ) {
                    Text("Yes, Log Out", color = RedSugar, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false } // Tutup pop up jika batal
                ) {
                    Text("Cancel", color = TextGray, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
fun ProfileMenuItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = Color.Black)
        Spacer(modifier = Modifier.width(16.dp))
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.Black)
    }
}

@Composable
private fun ReadOnlyPrivacyPolicyScreen(onBackClick: () -> Unit) {
    var privacyPolicyText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        try {
            privacyPolicyText = Res.readBytes("files/privacy_policy.md").decodeToString()
        } catch (e: Exception) {
            e.printStackTrace()
            privacyPolicyText = "**Gagal memuat Kebijakan Privasi.**"
        } finally {
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        DetailHeader(
            title = "Kebijakan Privasi",
            onBackClick = onBackClick,
            backgroundColor = GreenPrimary
        )

        Card(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = if (isLoading) Alignment.Center else Alignment.TopStart
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = GreenPrimary)
                } else {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Markdown(
                            content = privacyPolicyText,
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
    }
}