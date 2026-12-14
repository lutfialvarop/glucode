package com.lutfialvarop.glucode.ui.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.lutfialvarop.glucode.model.ScanResult
import com.lutfialvarop.glucode.theme.*
import com.lutfialvarop.glucode.ui.camera.CameraPreview
import com.lutfialvarop.glucode.ui.camera.rememberCameraController
import com.lutfialvarop.glucode.ui.components.HeaderComponent
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import kotlinx.coroutines.launch

@Composable
fun ScanScreen(
    onProfileClick: () -> Unit
) {
    val factory = rememberPermissionsControllerFactory()
    val controller = remember(factory) { factory.createPermissionsController() }
    val scope = rememberCoroutineScope()
    var isCameraGranted by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    BindEffect(controller)

    suspend fun checkCameraPermission() {
        try {
            val cameraState = controller.getPermissionState(Permission.CAMERA)
            if (cameraState == PermissionState.Granted) {
                isCameraGranted = true
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { checkCameraPermission() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        checkCameraPermission()
    }

    val viewModel = remember { DashboardViewModel() }
    val state by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(BackgroundLight)) {
        HeaderComponent(onProfileClick = onProfileClick)

        if (isCameraGranted) {
            CameraScreenContent(
                viewModel = viewModel,
                state = state
            )
        } else {
            PermissionScreenContent(
                controller = controller,
                onGranted = { isCameraGranted = true }
            )
        }
    }
}

@Composable
fun PermissionScreenContent(
    controller: PermissionsController,
    onGranted: () -> Unit
) {
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.CameraAlt, null, Modifier.size(80.dp), tint = GreenPrimary)
        Spacer(Modifier.height(24.dp))
        Text(
            "Izin Kamera Diperlukan",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Aplikasi membutuhkan akses kamera untuk memindai label nutrisi makanan.",
            textAlign = TextAlign.Center,
            color = TextDarkGray
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = {
                scope.launch {
                    try {
                        controller.providePermission(Permission.CAMERA)
                        onGranted()
                    } catch (e: Exception) {
                        controller.openAppSettings()
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Settings, null, tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("Izinkan Kamera", fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
fun CameraScreenContent(
    viewModel: DashboardViewModel,
    state: DashboardUiState
) {
    val cameraController = rememberCameraController()

    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {

        if (!state.isCapturing && !state.isProcessingOcr) {
            CameraPreview(
                controller = cameraController,
                modifier = Modifier.fillMaxSize(),
                onPhotoCaptured = { bytes ->
                    viewModel.processImage(bytes)
                }
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                if (state.isCapturing) {
                    Text("Mengambil Gambar...", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bingkai Panduan Scan
        if (!state.isCapturing && !state.isProcessingOcr) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(size = 250.dp)
                    .border(
                        width = 2.dp,
                        color = Color.White.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Arahkan kamera ke\nlabel informasi nilai gizi",
                        textAlign = TextAlign.Center,
                        color = Color.White
                    )
                }
            }
        }

        // Bar Kontrol Kamera: [Flash] — [Shutter Foto] — [Flip Camera]
        if (!state.isCapturing && !state.isProcessingOcr) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                // 1. Tombol Flash (nonaktif otomatis saat memakai kamera depan)
                val flashAvailable = !cameraController.isFrontCamera
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (cameraController.isFlashOn && flashAvailable) GreenPrimary
                            else Color.Black.copy(alpha = 0.5f)
                        )
                        .clickable(enabled = flashAvailable) {
                            cameraController.toggleFlash()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (cameraController.isFlashOn && flashAvailable) {
                            Icons.Default.FlashOn
                        } else {
                            Icons.Default.FlashOff
                        },
                        contentDescription = "Toggle Flash",
                        tint = if (flashAvailable) Color.White else Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                // 2. Tombol Utama Ambil Foto
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(color = GreenPrimary)
                        .clickable {
                            viewModel.startCapture()
                            cameraController.capture()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = "Foto",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // 3. Tombol Flip Camera (Depan / Belakang)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable {
                            cameraController.flipCamera()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = "Ganti Kamera",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        if (state.isProcessingOcr) {
            ScanResultSkeletonDialog()
        }

        if (state.showResultSheet && state.scanResult != null) {
            ScanResultDialog(
                data = state.scanResult,
                onDismiss = {
                    viewModel.dismissSheet()
                    cameraController.resume()
                },
                onConsume = {
                    viewModel.saveToHistory("Hasil Pemindaian AI")
                    cameraController.resume()
                }
            )
        }

        if (state.errorMessage != null) {
            AlertDialog(
                onDismissRequest = {
                    viewModel.dismissSheet()
                    cameraController.resume()
                },
                title = { Text("Terjadi Kesalahan", fontWeight = FontWeight.Bold, color = Color.Red) },
                text = { Text(state.errorMessage) },
                containerColor = Color.White,
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.dismissSheet()
                        cameraController.resume()
                    }) {
                        Text("Coba Lagi", color = GreenPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}

@Composable
fun ScanResultSkeletonDialog() {
    val skeletonColor = Color.LightGray.copy(alpha = 0.5f)

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column {
                Box(modifier = Modifier.fillMaxWidth().background(GreenPrimary).padding(16.dp)) {
                    Text(
                        "Menganalisis Gizi...",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = GreenPrimary, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth().height(140.dp)) {
                        Column(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(skeletonColor, RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(skeletonColor, RoundedCornerShape(8.dp))
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(skeletonColor, RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(skeletonColor, RoundedCornerShape(8.dp))
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(0.9f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(80.dp)
                                    .height(20.dp)
                                    .background(skeletonColor, RoundedCornerShape(4.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(skeletonColor, RoundedCornerShape(12.dp))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .background(skeletonColor, RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .background(skeletonColor, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .weight(1.5f)
                                .height(48.dp)
                                .background(skeletonColor, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScanResultDialog(
    data: ScanResult,
    onDismiss: () -> Unit,
    onConsume: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = BackgroundLight)
        ) {
            Column {
                Box(modifier = Modifier.fillMaxWidth().background(GreenPrimary).padding(16.dp)) {
                    Text(
                        "Hasil Pemindaian",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterEnd).size(24.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Kandungan Gizi",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1.1f)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            "Rekomendasi",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(0.9f),
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth().height(140.dp)) {
                        Column(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                SmallNutritionBox(
                                    "Kalori",
                                    "${data.calories} kkal",
                                    OrangeCalories,
                                    Modifier.weight(1f).fillMaxHeight()
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                SmallNutritionBox(
                                    "Gula",
                                    "${data.sugarGrams.toInt()} g",
                                    RedSugar,
                                    Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                SmallNutritionBox(
                                    "Natrium",
                                    "${data.natriumMg.toInt()} mg",
                                    GreenPrimary,
                                    Modifier.weight(1f).fillMaxHeight()
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                SmallNutritionBox(
                                    "Lemak",
                                    "${data.fatGrams.toInt()} g",
                                    YellowFat,
                                    Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(0.9f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                data.recommendation,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = Color.Black
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            val gradeColor =
                                if (data.grade == "F" || data.recommendation == "Hindari") RedSugar else GreenPrimary
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(gradeColor, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Skor", color = Color.White, fontSize = 14.sp)
                                    Text(
                                        data.grade,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 48.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = data.details,
                        fontSize = 12.sp,
                        color = TextDarkGray,
                        textAlign = TextAlign.Justify
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(1.dp, TextGray)
                        ) {
                            Text("Batal", color = TextDarkGray, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Button(
                            onClick = onConsume,
                            modifier = Modifier.weight(1.5f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                            shape = CircleShape
                        ) {
                            Text("Konsumsi", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmallNutritionBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(color.copy(alpha = 0.8f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Text(label, fontSize = 11.sp, color = Color.White)
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}