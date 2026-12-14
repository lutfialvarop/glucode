package com.lutfialvarop.glucode

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lutfialvarop.glucode.data.DailySummaryManager
import com.lutfialvarop.glucode.theme.GluCodeTheme
import com.lutfialvarop.glucode.theme.GreenPrimary
import com.lutfialvarop.glucode.ui.chatbot.ChatbotScreen
import com.lutfialvarop.glucode.ui.home.CardLibraryScreen
import com.lutfialvarop.glucode.ui.home.HomeScreen
import com.lutfialvarop.glucode.ui.home.NutritionExpandedScreen
import com.lutfialvarop.glucode.ui.home.NutritionHistoryDetailScreen
import com.lutfialvarop.glucode.ui.profile.ProfileScreen
import com.lutfialvarop.glucode.ui.scan.ScanScreen
import com.lutfialvarop.glucode.utils.SetStatusBarColor
import com.lutfialvarop.glucode.ui.components.CreateCardDialog
import com.lutfialvarop.glucode.ui.onboarding.BmiScreen
import com.lutfialvarop.glucode.ui.onboarding.OnboardingScreen
import com.russhwolf.settings.Settings // <-- Import Settings

// ALUR UTAMA APLIKASI
enum class AppRootFlow {
    ONBOARDING,
    BMI,
    MAIN_APP
}

enum class BottomNavItem(val title: String, val icon: ImageVector) {
    Home("Home", Icons.Default.Home),
    Scan("Scan", Icons.Default.CameraAlt),
    Chatbot("Chatbot", Icons.Default.ChatBubbleOutline)
}

@Composable
fun App() {
    GluCodeTheme {
        // 1. Inisialisasi Settings untuk membaca memori lokal
        val settings = remember { Settings() }

        // 2. Tentukan halaman pertama yang dibuka berdasarkan status penyimpanan lokal
        val isOnboardingFinished = settings.getBoolean("is_onboarding_finished", false)
        val startDestination = if (isOnboardingFinished) {
            AppRootFlow.MAIN_APP
        } else {
            AppRootFlow.ONBOARDING
        }

        // STATE ROOT NAVIGASI (Mengontrol alur awal)
        var currentRootFlow by remember { mutableStateOf(startDestination) }

        when (currentRootFlow) {
            AppRootFlow.ONBOARDING -> {
                OnboardingScreen(
                    onAgreeClicked = { currentRootFlow = AppRootFlow.BMI }
                )
            }
            AppRootFlow.BMI -> {
                BmiScreen(
                    onGoalSet = {
                        // Karena BmiScreen sudah menyimpan data ke Settings secara internal,
                        // kita hanya perlu mengarahkan navigasi ke MAIN_APP
                        currentRootFlow = AppRootFlow.MAIN_APP
                    }
                )
            }
            AppRootFlow.MAIN_APP -> {
                LaunchedEffect(Unit) {
                    DailySummaryManager.ensureDailySummaryGenerated()
                }
                // ==========================================
                // INI ADALAH KODE MAIN APP KAMU YANG ASLI
                // ==========================================
                var currentScreen by remember { mutableStateOf(BottomNavItem.Home) }

                // SEMUA STATE NAVIGASI INTERNAL
                var showNutritionDetail by remember { mutableStateOf(false) }
                var showNutritionHistory by remember { mutableStateOf(false) }
                var showCreateCardDialog by remember { mutableStateOf(false) }
                var showProfileScreen by remember { mutableStateOf(false) }
                var showCardLibrary by remember { mutableStateOf(false) }

                // URUTAN PRIORITAS HALAMAN
                if (showProfileScreen) {
                    SystemBackHandler { showProfileScreen = false }
                    ProfileScreen(onBackClick = { showProfileScreen = false })

                } else if (showCardLibrary) {
                    SystemBackHandler { showCardLibrary = false }
                    CardLibraryScreen(onBackClick = { showCardLibrary = false })

                } else if (showNutritionHistory) {
                    SystemBackHandler { showNutritionHistory = false }
                    NutritionHistoryDetailScreen(onBackClick = { showNutritionHistory = false })

                } else if (showNutritionDetail) {
                    SystemBackHandler { showNutritionDetail = false }
                    NutritionExpandedScreen(
                        onBackClick = { showNutritionDetail = false },
                        onSeeAllHistoryClick = { showNutritionHistory = true }
                    )

                } else {
                    SetStatusBarColor(GreenPrimary)
                    Scaffold(
                        bottomBar = {
                            NavigationBar(
                                containerColor = Color.White,
                                tonalElevation = 8.dp
                            ) {
                                BottomNavItem.entries.forEach { item ->
                                    NavigationBarItem(
                                        selected = currentScreen == item,
                                        onClick = { currentScreen = item },
                                        icon = { Icon(item.icon, contentDescription = item.title) },
                                        label = { Text(item.title) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = GreenPrimary,
                                            selectedTextColor = GreenPrimary,
                                            indicatorColor = Color(0xFFE8F8F5) // Hijau sangat transparan
                                        )
                                    )
                                }
                            }
                        },
                        floatingActionButton = {
                            if (currentScreen == BottomNavItem.Home) {
                                FloatingActionButton(
                                    onClick = { showCreateCardDialog = true },
                                    containerColor = GreenPrimary,
                                    contentColor = Color.White,
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add")
                                }
                            }
                        }
                    ) { paddingValues ->
                        Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                            when (currentScreen) {
                                BottomNavItem.Home -> HomeScreen(
                                    onNutritionCardClick = { showNutritionDetail = true },
                                    onProfileClick = { showProfileScreen = true },
                                    onSeeAllClick = { showCardLibrary = true }
                                )
                                BottomNavItem.Scan -> ScanScreen(
                                    onProfileClick = { showProfileScreen = true }
                                )
                                BottomNavItem.Chatbot -> ChatbotScreen()
                            }
                        }
                    }
                }

                if (showCreateCardDialog) {
                    CreateCardDialog(onDismiss = { showCreateCardDialog = false })
                }
            }
        }
    }
}