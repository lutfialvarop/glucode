package com.lutfialvarop.glucode.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = BackgroundLight,
    secondary = BlueAccent,
    background = BackgroundLight,
    surface = BackgroundLight,
    onBackground = DarkText,
    onSurface = DarkText
)

// Jika nanti butuh dark mode, bisa ditambahkan DarkColors di sini

@Composable
fun GluCodeTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(), // KMP support deteksi dark mode bawaan OS
    content: @Composable () -> Unit
) {
    val colors = if (!useDarkTheme) {
        LightColors
    } else {
        LightColors // Fallback ke LightColors dulu jika belum buat desain Dark Mode
    }

    MaterialTheme(
        colorScheme = colors,
        typography = getAppTypography(),
        content = content
    )
}