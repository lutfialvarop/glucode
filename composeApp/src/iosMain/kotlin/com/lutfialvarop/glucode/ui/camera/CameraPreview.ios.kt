package com.lutfialvarop.glucode.ui.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

actual class CameraController {
    actual fun capture() {}
    actual fun pause() {}
    actual fun resume() {}
}

@Composable
actual fun rememberCameraController(): CameraController {
    return remember { CameraController() }
}

@Composable
actual fun CameraPreview(
    controller: CameraController,
    modifier: Modifier,
    onPhotoCaptured: (ByteArray) -> Unit
) {
    Box(modifier = modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        Text("Kamera iOS belum diimplementasi", color = Color.White)
    }
}