package com.lutfialvarop.glucode

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

// Implementasi khusus Android: Gunakan BackHandler bawaan Jetpack Compose
@Composable
actual fun SystemBackHandler(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
}