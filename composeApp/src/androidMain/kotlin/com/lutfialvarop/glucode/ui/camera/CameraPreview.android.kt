package com.lutfialvarop.glucode.ui.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.camera.core.Camera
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
import java.io.ByteArrayOutputStream

actual class CameraController(private val context: Context) {
    private var _isFlashOn by mutableStateOf(false)
    actual val isFlashOn: Boolean
        get() = _isFlashOn

    private var _isFrontCamera by mutableStateOf(false)
    actual val isFrontCamera: Boolean
        get() = _isFrontCamera

    internal var camera: Camera? = null
    internal var imageCapture: ImageCapture? = null
    internal var onCaptureCallback: ((ByteArray) -> Unit)? = null

    actual fun toggleFlash() {
        if (_isFrontCamera) return
        _isFlashOn = !_isFlashOn
        applyFlashState()
    }

    actual fun flipCamera() {
        _isFrontCamera = !_isFrontCamera
        if (_isFrontCamera) {
            _isFlashOn = false
        }
    }

    internal fun applyFlashState() {
        val cam = camera ?: return
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(_isFlashOn)
        }
        imageCapture?.flashMode = if (_isFlashOn) {
            ImageCapture.FLASH_MODE_ON
        } else {
            ImageCapture.FLASH_MODE_OFF
        }
    }

    actual fun capture() {
        val captureUseCase = imageCapture ?: return
        val executor = ContextCompat.getMainExecutor(context)

        captureUseCase.takePicture(
            executor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bytes = imageProxyToByteArray(image, mirrorHorizontally = _isFrontCamera)
                    image.close()
                    _isFlashOn = false
                    applyFlashState()
                    onCaptureCallback?.invoke(bytes)
                }

                override fun onError(exception: ImageCaptureException) {
                    exception.printStackTrace()
                    _isFlashOn = false
                    applyFlashState()
                }
            }
        )
    }

    actual fun resume() {
        applyFlashState()
    }

    private fun imageProxyToByteArray(image: ImageProxy, mirrorHorizontally: Boolean): ByteArray {
        val buffer = image.planes[0].buffer
        val rawBytes = ByteArray(buffer.remaining())
        buffer.get(rawBytes)

        val originalBitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
        val matrix = Matrix().apply {
            postRotate(image.imageInfo.rotationDegrees.toFloat())
            if (mirrorHorizontally) {
                postScale(-1f, 1f)
            }
        }
        val rotatedBitmap = Bitmap.createBitmap(
            originalBitmap, 0, 0, originalBitmap.width, originalBitmap.height, matrix, true
        )

        val stream = ByteArrayOutputStream()
        rotatedBitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        return stream.toByteArray()
    }
}

@Composable
actual fun rememberCameraController(): CameraController {
    val context = LocalContext.current
    return remember { CameraController(context) }
}

@Composable
actual fun CameraPreview(
    controller: CameraController,
    modifier: Modifier,
    onPhotoCaptured: (ByteArray) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    LaunchedEffect(onPhotoCaptured) {
        controller.onCaptureCallback = onPhotoCaptured
    }

    LaunchedEffect(controller.isFrontCamera) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            val cameraSelector = if (controller.isFrontCamera) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }

            try {
                cameraProvider.unbindAll()
                val boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageCapture
                )
                controller.camera = boundCamera
                controller.imageCapture = imageCapture
                controller.applyFlashState()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}