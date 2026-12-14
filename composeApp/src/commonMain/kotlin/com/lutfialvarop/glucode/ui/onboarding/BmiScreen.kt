package com.lutfialvarop.glucode.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lutfialvarop.glucode.theme.BackgroundLight
import com.lutfialvarop.glucode.theme.GreenPrimary
import com.russhwolf.settings.Settings
import kotlin.math.round

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BmiScreen(onGoalSet: () -> Unit) {
    // Inisialisasi Penyimpanan Lokal
    val settings = remember { Settings() }

    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Otomatis (BMI)", "Manual")

    // State untuk Tab Otomatis
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var isMale by remember { mutableStateOf(true) }
    var calculatedBmi by remember { mutableStateOf<Float?>(null) }

    var autoCalories by remember { mutableStateOf(0) }
    var autoFat by remember { mutableStateOf(0) }
    var autoSugar by remember { mutableStateOf(0) }
    var autoNatrium by remember { mutableStateOf(0) }

    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    var userAge by remember { mutableStateOf<Int?>(null) }

    // State untuk Tab Manual (Sudah terisi nilai Default Standar Kemenkes RI)
    var manualCal by remember { mutableStateOf("2100") }
    var manualFat by remember { mutableStateOf("67") }
    var manualSugar by remember { mutableStateOf("50") }
    var manualNatrium by remember { mutableStateOf("2000") }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val currentMillis = kotlin.time.Clock.System.now().toEpochMilliseconds()
                        userAge = ((currentMillis - millis) / 31556952000L).toInt().coerceAtLeast(0)
                    }
                    showDatePicker = false
                }) { Text("Pilih", color = GreenPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal", color = Color.Gray) }
            },
            colors = DatePickerDefaults.colors(containerColor = Color.White)
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    selectedDayContainerColor = GreenPrimary,
                    todayDateBorderColor = GreenPrimary,
                    todayContentColor = GreenPrimary
                )
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(BackgroundLight).padding(horizontal = 24.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Target Gizi Harian", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = GreenPrimary, modifier = Modifier.padding(top = 32.dp, bottom = 8.dp))
        Text("Tentukan batas maksimal konsumsi nutrisi harian Anda.", fontSize = 14.sp, color = Color.Gray, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 24.dp))

        // TAB HEADER
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = GreenPrimary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(tabPositions[selectedTab]), color = GreenPrimary)
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title, fontWeight = FontWeight.Bold, color = if (selectedTab == index) GreenPrimary else Color.Gray) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ==========================================
        // KONTEN TAB 0: OTOMATIS (BMI)
        // ==========================================
        if (selectedTab == 0) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Button(
                    onClick = { isMale = true },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isMale) GreenPrimary else Color.White, contentColor = if (isMale) Color.White else Color.Gray),
                    shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(GreenPrimary))
                ) { Text("Pria") }

                Button(
                    onClick = { isMale = false },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (!isMale) GreenPrimary else Color.White, contentColor = if (!isMale) Color.White else Color.Gray),
                    shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(GreenPrimary))
                ) { Text("Wanita") }
            }

            OutlinedTextField(
                value = if (userAge != null) "$userAge Tahun" else "",
                onValueChange = {},
                readOnly = true,
                label = { Text("Tanggal Lahir (Umur)", color = GreenPrimary) },
                trailingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, tint = GreenPrimary) },
                modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
                enabled = false,
                colors = OutlinedTextFieldDefaults.colors(disabledTextColor = Color.Black, disabledBorderColor = GreenPrimary, disabledLabelColor = GreenPrimary, disabledTrailingIconColor = GreenPrimary)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = weight, onValueChange = { weight = it }, label = { Text("Berat (kg)", color = GreenPrimary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenPrimary, cursorColor = GreenPrimary)
                )
                Spacer(modifier = Modifier.width(16.dp))
                OutlinedTextField(
                    value = height, onValueChange = { height = it }, label = { Text("Tinggi (cm)", color = GreenPrimary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenPrimary, cursorColor = GreenPrimary)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val w = weight.toFloatOrNull()
                    val h = height.toFloatOrNull()
                    if (w != null && h != null && h > 0 && userAge != null) {
                        calculatedBmi = w / ((h / 100) * (h / 100))
                        val bmr = if (isMale) (10 * w) + (6.25f * h) - (5 * userAge!!) + 5 else (10 * w) + (6.25f * h) - (5 * userAge!!) - 161

                        autoCalories = (bmr * 1.2f).toInt()
                        autoFat = ((autoCalories * 0.25f) / 9f).toInt() // 25% kalori dari lemak
                        autoSugar = 50 // Batas aman standar WHO
                        autoNatrium = 2000 // Batas standar Kementerian Kesehatan

                        manualCal = autoCalories.toString()
                        manualFat = autoFat.toString()
                        manualSugar = autoSugar.toString()
                        manualNatrium = autoNatrium.toString()
                    }
                },
                enabled = weight.isNotEmpty() && height.isNotEmpty() && userAge != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary, disabledContainerColor = Color.LightGray),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Hitung Rekomendasi", fontWeight = FontWeight.Bold, color = Color.White) }

            if (calculatedBmi != null) {
                val bmiRounded = ((calculatedBmi!! * 10f).toInt() / 10f).toString()
                Spacer(modifier = Modifier.height(24.dp))
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("BMI: $bmiRounded • Hasil Rekomendasi Anda:", fontWeight = FontWeight.Bold, color = GreenPrimary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Kalori: ${autoCalories} kkal", color = Color.DarkGray)
                            Text("Lemak: ${autoFat} g", color = Color.DarkGray)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Gula: ${autoSugar} g", color = Color.DarkGray)
                            Text("Natrium: ${autoNatrium} mg", color = Color.DarkGray)
                        }
                    }
                }
            }
        }
        // ==========================================
        // KONTEN TAB 1: PURE MANUAL DENGAN PREFERENSI USER
        // ==========================================
        else {
            // Kotak Informasi Banner Standar Kemenkes
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F8F5)), // Hijau sangat muda
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = "Info", tint = GreenPrimary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Angka di bawah adalah standar AKG dari Kemenkes RI. Anda bebas mengubahnya sesuai preferensi atau saran dokter.",
                        fontSize = 12.sp,
                        color = Color.DarkGray,
                        lineHeight = 16.sp
                    )
                }
            }

            OutlinedTextField(value = manualCal, onValueChange = { manualCal = it }, label = { Text("Target Kalori (kkal)", color = GreenPrimary) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenPrimary, cursorColor = GreenPrimary))
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = manualFat, onValueChange = { manualFat = it }, label = { Text("Batas Lemak (g)", color = GreenPrimary) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenPrimary, cursorColor = GreenPrimary))
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = manualSugar, onValueChange = { manualSugar = it }, label = { Text("Batas Gula (g)", color = GreenPrimary) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenPrimary, cursorColor = GreenPrimary))
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = manualNatrium, onValueChange = { manualNatrium = it }, label = { Text("Batas Natrium (mg)", color = GreenPrimary) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenPrimary, cursorColor = GreenPrimary))
        }

        Spacer(modifier = Modifier.height(32.dp))

        // TOMBOL SIMPAN KE LOKAL (DATASTORE)
        val isManualValid = manualCal.isNotEmpty() && manualFat.isNotEmpty() && manualSugar.isNotEmpty() && manualNatrium.isNotEmpty()
        val isReadyToSave = if (selectedTab == 0) calculatedBmi != null else isManualValid

        Button(
            onClick = {
                val finalCal = if (selectedTab == 0) autoCalories else manualCal.toIntOrNull() ?: 2100
                val finalFat = if (selectedTab == 0) autoFat else manualFat.toIntOrNull() ?: 67
                val finalSugar = if (selectedTab == 0) autoSugar else manualSugar.toIntOrNull() ?: 50
                val finalNatrium = if (selectedTab == 0) autoNatrium else manualNatrium.toIntOrNull() ?: 2000

                // PROSES SIMPAN KE PENYIMPANAN LOKAL HP
                settings.putInt("target_calories", finalCal)
                settings.putInt("target_fat", finalFat)
                settings.putInt("target_sugar", finalSugar)
                settings.putInt("target_natrium", finalNatrium)

                settings.putBoolean("is_onboarding_finished", true)

                onGoalSet()
            },
            enabled = isReadyToSave,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary, disabledContainerColor = Color.LightGray),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text("Simpan & Lanjut ke Beranda", color = Color.White, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}