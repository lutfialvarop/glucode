package com.lutfialvarop.glucode.ui.camera

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// 1. Deklarasi Controller yang diharapkan ada di tiap platform
expect class CameraController() {
    fun capture()
    fun pause()
    fun resume()
}

// 2. Deklarasi fungsi pembuat Controller
@Composable
expect fun rememberCameraController(): CameraController

// 3. Deklarasi UI Kamera
@Composable
expect fun CameraPreview(
    controller: CameraController,
    modifier: Modifier = Modifier,
    onPhotoCaptured: (ByteArray) -> Unit
)