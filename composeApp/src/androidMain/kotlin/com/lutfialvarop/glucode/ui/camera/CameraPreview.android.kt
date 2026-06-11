package com.lutfialvarop.glucode.ui.camera

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.nio.ByteBuffer
import java.util.concurrent.Executor

actual class CameraController {
    internal var imageCapture: ImageCapture? = null
    internal var executor: Executor? = null
    internal var onPhotoCapturedCallback: ((ByteArray) -> Unit)? = null

    actual fun capture() {
        val capture = imageCapture ?: return
        val exec = executor ?: return

        capture.takePicture(
            exec,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    // Ekstrak ByteArray (JPEG) dari ImageProxy
                    val buffer: ByteBuffer = image.planes[0].buffer
                    val bytes = ByteArray(buffer.remaining())
                    buffer.get(bytes)

                    onPhotoCapturedCallback?.invoke(bytes)
                    image.close()
                }

                override fun onError(exception: ImageCaptureException) {
                    exception.printStackTrace()
                }
            }
        )
    }

    actual fun pause() {
        // Logika pause (opsional, karena camera bind to lifecycle)
    }

    actual fun resume() {
        // Logika resume
    }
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
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Update callback agar dipicu saat foto selesai diambil
    controller.onPhotoCapturedCallback = onPhotoCaptured

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                // Skala kamera agar memenuhi layar tanpa terpotong aneh
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }

            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageCapture = ImageCapture.Builder().build()

                // Simpan referensi capture ke dalam controller kita
                controller.imageCapture = imageCapture
                controller.executor = ContextCompat.getMainExecutor(ctx)

                // Gunakan kamera belakang
                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageCapture
                    )
                } catch (exc: Exception) {
                    exc.printStackTrace()
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        }
    )
}