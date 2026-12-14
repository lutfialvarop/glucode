package com.lutfialvarop.glucode.ui.camera

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

expect class CameraController {
    val isFlashOn: Boolean
    val isFrontCamera: Boolean

    fun capture()
    fun resume()
    fun toggleFlash()
    fun flipCamera()
}

@Composable
expect fun rememberCameraController(): CameraController

@Composable
expect fun CameraPreview(
    controller: CameraController,
    modifier: Modifier = Modifier,
    onPhotoCaptured: (ByteArray) -> Unit
)