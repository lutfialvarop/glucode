package com.lutfialvarop.glucode

import androidx.compose.runtime.Composable

// Membuat kontrak fungsi untuk menangkap tombol back
@Composable
expect fun SystemBackHandler(onBack: () -> Unit)