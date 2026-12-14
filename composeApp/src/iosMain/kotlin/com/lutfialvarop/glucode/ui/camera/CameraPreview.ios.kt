package com.lutfialvarop.glucode.ui.camera

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFoundation.*
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.QuartzCore.CATransaction
import platform.QuartzCore.kCATransactionDisableActions
import platform.UIKit.UIView
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_global_queue
import platform.darwin.dispatch_get_main_queue
import platform.posix.QOS_CLASS_USER_INITIATED
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
actual class CameraController {
    private var _isFlashOn by mutableStateOf(false)
    actual val isFlashOn: Boolean
        get() = _isFlashOn

    private var _isFrontCamera by mutableStateOf(false)
    actual val isFrontCamera: Boolean
        get() = _isFrontCamera

    internal var session: AVCaptureSession? = null
    internal var currentDevice: AVCaptureDevice? = null
    internal var photoOutput: AVCapturePhotoOutput? = null
    internal var onCaptureCallback: ((ByteArray) -> Unit)? = null
    private var activeDelegate: PhotoCaptureDelegate? = null

    actual fun toggleFlash() {
        if (_isFrontCamera) return
        _isFlashOn = !_isFlashOn
        applyTorch(_isFlashOn)
    }

    actual fun flipCamera() {
        _isFrontCamera = !_isFrontCamera
        if (_isFrontCamera) {
            _isFlashOn = false
            applyTorch(false)
        }
        configureCameraInput(useFront = _isFrontCamera)
    }

    internal fun configureCameraInput(useFront: Boolean) {
        val captureSession = session ?: return
        val desiredPosition = if (useFront) {
            AVCaptureDevicePositionFront
        } else {
            AVCaptureDevicePositionBack
        }

        val discoverySession = AVCaptureDeviceDiscoverySession.discoverySessionWithDeviceTypes(
            deviceTypes = listOf(AVCaptureDeviceTypeBuiltInWideAngleCamera),
            mediaType = AVMediaTypeVideo,
            position = desiredPosition
        )

        val newDevice = (discoverySession.devices.firstOrNull() as? AVCaptureDevice)
            ?: AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo)
            ?: return

        val newInput = try {
            AVCaptureDeviceInput.deviceInputWithDevice(newDevice, null)
        } catch (_: Exception) {
            null
        } ?: return

        captureSession.beginConfiguration()
        val existingInputs = captureSession.inputs.filterIsInstance<AVCaptureInput>()
        existingInputs.forEach { captureSession.removeInput(it) }

        if (captureSession.canAddInput(newInput)) {
            captureSession.addInput(newInput)
            currentDevice = newDevice
        }
        captureSession.commitConfiguration()
        applyTorch(_isFlashOn)
    }

    private fun applyTorch(enable: Boolean) {
        val device = currentDevice ?: return
        if (device.hasTorch && device.isTorchAvailable()) {
            try {
                device.lockForConfiguration(null)
                device.torchMode = if (enable) AVCaptureTorchModeOn else AVCaptureTorchModeOff
                device.unlockForConfiguration()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    actual fun capture() {
        val output = photoOutput ?: return
        val settings = AVCapturePhotoSettings.photoSettings()
        if (!_isFrontCamera && currentDevice?.hasFlash == true) {
            settings.flashMode = if (_isFlashOn) AVCaptureFlashModeOn else AVCaptureFlashModeOff
        }

        val delegate = PhotoCaptureDelegate { bytes ->
            _isFlashOn = false
            applyTorch(false)
            activeDelegate = null
            if (bytes != null) {
                onCaptureCallback?.invoke(bytes)
            }
        }
        activeDelegate = delegate
        output.capturePhotoWithSettings(settings, delegate)
    }

    actual fun resume() {
        applyTorch(_isFlashOn)
    }
}

private class PhotoCaptureDelegate(
    private val onCaptured: (ByteArray?) -> Unit
) : NSObject(), AVCapturePhotoCaptureDelegateProtocol {
    override fun captureOutput(
        output: AVCapturePhotoOutput,
        didFinishProcessingPhoto: AVCapturePhoto,
        error: NSError?
    ) {
        if (error != null) {
            onCaptured(null)
            return
        }
        val data = didFinishProcessingPhoto.fileDataRepresentation()
        onCaptured(data?.toByteArray())
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val size = this.length.toInt()
    if (size == 0) return ByteArray(0)
    return ByteArray(size).apply {
        usePinned { pinned ->
            memcpy(pinned.addressOf(0), this@toByteArray.bytes, this@toByteArray.length)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private class CameraPreviewUIView(
    private val previewLayer: AVCaptureVideoPreviewLayer
) : UIView(frame = platform.CoreGraphics.CGRectMake(0.0, 0.0, 0.0, 0.0)) {
    init {
        layer.addSublayer(previewLayer)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        CATransaction.begin()
        CATransaction.setValue(true, kCATransactionDisableActions)
        previewLayer.frame = bounds
        CATransaction.commit()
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
    LaunchedEffect(onPhotoCaptured) {
        controller.onCaptureCallback = onPhotoCaptured
    }

    val captureSession = remember {
        AVCaptureSession().apply {
            sessionPreset = AVCaptureSessionPresetPhoto
        }
    }

    val previewLayer = remember(captureSession) {
        AVCaptureVideoPreviewLayer(session = captureSession).apply {
            videoGravity = AVLayerVideoGravityResizeAspectFill
        }
    }

    DisposableEffect(captureSession) {
        val output = AVCapturePhotoOutput()
        if (captureSession.canAddOutput(output)) {
            captureSession.addOutput(output)
        }

        controller.session = captureSession
        controller.photoOutput = output
        controller.configureCameraInput(useFront = controller.isFrontCamera)

        dispatch_async(dispatch_get_global_queue(QOS_CLASS_USER_INITIATED.toLong(), 0u)) {
            captureSession.startRunning()
            dispatch_async(dispatch_get_main_queue()) {
                controller.resume()
            }
        }

        onDispose {
            if (captureSession.isRunning()) {
                captureSession.stopRunning()
            }
        }
    }

    UIKitView(
        factory = { CameraPreviewUIView(previewLayer) },
        modifier = modifier
    )
}