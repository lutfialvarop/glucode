package com.lutfialvarop.glucode.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lutfialvarop.glucode.data.DailySummaryManager
import com.lutfialvarop.glucode.data.LocalDatabase
import com.lutfialvarop.glucode.model.DailyGoal
import com.lutfialvarop.glucode.model.NutritionOverview
import com.lutfialvarop.glucode.theme.*
import com.lutfialvarop.glucode.ui.components.DetailHeader
import com.russhwolf.settings.Settings

// IMPORT LIBRARY DATETIME KMP
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

// Struktur data kalender dengan tambahan `fullDateString` untuk sinkronisasi Database
data class CalendarDay(val dayName: String, val date: Int, val fullDateString: String)

@Composable
fun NutritionExpandedScreen(
    onBackClick: () -> Unit,
    onSeeAllHistoryClick: () -> Unit = {}
) {
    // 1. Tarik Data Database & Settings
    val foodRecords by LocalDatabase.historyFlow.collectAsState()
    val dailySummaryText by DailySummaryManager.summaryText.collectAsState()
    val isGeneratingSummary by DailySummaryManager.isGenerating.collectAsState()
    val settings = remember { Settings() }

    LaunchedEffect(Unit) {
        DailySummaryManager.ensureDailySummaryGenerated()
    }

    // State untuk Target Harian
    var maxCal by remember { mutableStateOf(settings.getInt("target_calories", 2100)) }
    var maxSug by remember { mutableStateOf(settings.getInt("target_sugar", 50)) }
    var maxNat by remember { mutableStateOf(settings.getInt("target_natrium", 2000)) }
    var maxFat by remember { mutableStateOf(settings.getInt("target_fat", 67)) }

    val globalGoal = DailyGoal(maxCal, maxSug.toFloat(), maxNat.toFloat(), maxFat.toFloat())

    // ==========================================
    // LOGIKA KALENDER DINAMIS KMP
    // ==========================================
    // Ambil tanggal hari ini berdasarkan zona waktu HP pengguna
    val today = remember { kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date }
    val todayEpoch = today.toEpochDays()

    // ordinal: 0 = Senin, 6 = Minggu. Ini akan mencari hari Senin di minggu ini.
    val startOfWeekEpoch = todayEpoch - today.dayOfWeek.ordinal

    val monthNames = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
    val currentMonthStr = "${monthNames[today.monthNumber - 1]} ${today.year}"

    // Susun daftar 7 hari (Senin - Minggu)
    val weekDays = remember {
        (0..6).map { offset ->
            val date = LocalDate.fromEpochDays(startOfWeekEpoch + offset)
            val dayNameIndo = when (date.dayOfWeek.ordinal) {
                0 -> "Sen"; 1 -> "Sel"; 2 -> "Rab"; 3 -> "Kam"; 4 -> "Jum"; 5 -> "Sab"; else -> "Min"
            }
            // Buat format tanggal yang pas dengan format di Database ("2 Juni 2026")
            val fullDateStr = "${date.dayOfMonth} ${monthNames[date.monthNumber - 1]} ${date.year}"
            CalendarDay(dayNameIndo, date.dayOfMonth, fullDateStr)
        }
    }

    // Default pilihan saat layar dibuka adalah tanggal hari ini
    val todayFullDateString = "${today.dayOfMonth} $currentMonthStr"
    var selectedDate by remember { mutableStateOf(today.dayOfMonth) }
    var selectedFullDateStr by remember { mutableStateOf(todayFullDateString) }

    var showGoalDialog by remember { mutableStateOf(false) }

    // 2. Kalkulasi Data Khusus untuk Tanggal yang Sedang Diklik
    val dailyFoods = foodRecords.filter { it.date == selectedFullDateStr }

    val currentOverview = NutritionOverview(
        currentCalories = dailyFoods.sumOf { it.calories },
        sugarGrams = dailyFoods.map { it.sugarGrams }.sum(),
        natriumMg = dailyFoods.map { it.natriumMg }.sum(),
        fatGrams = dailyFoods.map { it.fatGrams }.sum(),
        goal = globalGoal
    )

    Column(modifier = Modifier.fillMaxSize().background(BackgroundLight)) {
        DetailHeader(
            title = "Detail Gizi",
            onBackClick = onBackClick,
            backgroundColor = GreenPrimary
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // --- KARTU UTAMA (KALORI & NUTRISI) ---
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { if (currentOverview.goal.maxCalories > 0) (currentOverview.currentCalories.toFloat() / currentOverview.goal.maxCalories).coerceIn(0f, 1f) else 0f },
                            color = OrangeCalories,
                            trackColor = OrangeCalories.copy(alpha = 0.2f),
                            strokeWidth = 10.dp,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.fillMaxSize()
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Kalori", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextDarkGray)
                            Text("${currentOverview.currentCalories}", fontWeight = FontWeight.Bold, fontSize = 24.sp)
                            Text("/ ${currentOverview.goal.maxCalories} kkal", fontSize = 11.sp, color = TextGray)
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f).height(120.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                        MacroRowExpanded("Gula", currentOverview.sugarGrams, currentOverview.goal.maxSugarGrams, "g", RedSugar)
                        MacroRowExpanded("Natrium", currentOverview.natriumMg, currentOverview.goal.maxNatriumMg, "mg", GreenPrimary)
                        MacroRowExpanded("Lemak", currentOverview.fatGrams, currentOverview.goal.maxFatGrams, "g", YellowFat)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { showGoalDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Atur Target Harian", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- KARTU KALENDER (TERHUBUNG DATABASE) ---
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(currentMonthStr, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "Lihat Semua >",
                            color = GreenPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onSeeAllHistoryClick() }
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        weekDays.forEach { day ->
                            // Penanda waktu agar UI pintar membedakan (Lewat, Hari ini, atau Mendatang)
                            val loopDateEpoch = LocalDate.fromEpochDays(startOfWeekEpoch + weekDays.indexOf(day)).toEpochDays()
                            val isToday = loopDateEpoch == todayEpoch
                            val isFuture = loopDateEpoch > todayEpoch
                            val isPast = loopDateEpoch < todayEpoch
                            val isSelected = day.date == selectedDate

                            // Kalkulasi Database untuk Hari Tersebut
                            val foodsForThisDay = foodRecords.filter { it.date == day.fullDateString }

                            val hasData = foodsForThisDay.isNotEmpty()
                            val dayCal = foodsForThisDay.sumOf { it.calories }
                            val daySug = foodsForThisDay.map { it.sugarGrams }.sum()
                            val dayNat = foodsForThisDay.map { it.natriumMg }.sum()
                            val dayFat = foodsForThisDay.map { it.fatGrams }.sum()

                            // Cek apakah hari ini melanggar batas (Hanya jika ada makanan yang dicatat)
                            val isExceeded = hasData && (
                                    dayCal > maxCal ||
                                            daySug > maxSug ||
                                            dayNat > maxNat ||
                                            dayFat > maxFat
                                    )

                            val boxBgColor = when {
                                isFuture || isToday -> Color.Transparent
                                isPast && isExceeded -> RedSugar.copy(alpha = 0.15f)
                                isPast && !isExceeded && hasData -> GreenPrimary.copy(alpha = 0.15f)
                                else -> Color.Transparent
                            }

                            val boxBorderColor = when {
                                isFuture -> Color(0xFFE0E0E0)
                                isToday && isExceeded -> RedSugar
                                isToday && !isExceeded -> GreenPrimary
                                isPast && isExceeded -> RedSugar.copy(alpha = 0.5f)
                                isPast && !isExceeded && hasData -> GreenPrimary.copy(alpha = 0.5f)
                                else -> Color(0xFFE0E0E0)
                            }

                            val borderWidth = if (isToday || isSelected) 2.dp else 1.dp
                            val textColor = if (isFuture) Color(0xFFBDBDBD) else TextDarkGray

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(day.dayName, fontSize = 11.sp, color = TextGray)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(boxBgColor, RoundedCornerShape(8.dp))
                                        .border(borderWidth, boxBorderColor, RoundedCornerShape(8.dp))
                                        .clip(RoundedCornerShape(8.dp))
                                        // Mencegah klik di masa depan
                                        .clickable(enabled = !isFuture) {
                                            selectedDate = day.date
                                            selectedFullDateStr = day.fullDateString
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${day.date}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textColor)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- KARTU RINGKASAN ---
            if (isGeneratingSummary || !dailySummaryText.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Ringkasan", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        if (isGeneratingSummary) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    color = GreenPrimary,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    "Menyiapkan ringkasan harianmu...",
                                    fontSize = 14.sp,
                                    color = TextGray
                                )
                            }
                        } else {
                            Text(
                                text = dailySummaryText.orEmpty(),
                                fontSize = 14.sp,
                                color = TextDarkGray,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    if (showGoalDialog) {
        GoalChangeDialog(
            currentGoal = globalGoal,
            onDismiss = { showGoalDialog = false },
            onSave = { newGoal ->
                // SIMPAN TARGET BARU KE SETTINGS (GLOBAL)
                settings.putInt("target_calories", newGoal.maxCalories)
                settings.putInt("target_sugar", newGoal.maxSugarGrams.toInt())
                settings.putInt("target_natrium", newGoal.maxNatriumMg.toInt())
                settings.putInt("target_fat", newGoal.maxFatGrams.toInt())

                // Update UI secara Instan
                maxCal = newGoal.maxCalories
                maxSug = newGoal.maxSugarGrams.toInt()
                maxNat = newGoal.maxNatriumMg.toInt()
                maxFat = newGoal.maxFatGrams.toInt()

                showGoalDialog = false
            }
        )
    }
}

@Composable
fun GoalChangeDialog(
    currentGoal: DailyGoal,
    onDismiss: () -> Unit,
    onSave: (DailyGoal) -> Unit
) {
    var selectedMode by remember { mutableStateOf(0) } // 0 = Manual, 1 = Otomatis (BMI)

    var calInput by remember { mutableStateOf(currentGoal.maxCalories.toString()) }
    var sugInput by remember { mutableStateOf(currentGoal.maxSugarGrams.toInt().toString()) }
    var sodInput by remember { mutableStateOf(currentGoal.maxNatriumMg.toInt().toString()) }
    var fatInput by remember { mutableStateOf(currentGoal.maxFatGrams.toInt().toString()) }

    // State untuk mode BMI
    var isMale by remember { mutableStateOf(true) }
    var ageInput by remember { mutableStateOf("") }
    var weightInput by remember { mutableStateOf("") }
    var heightInput by remember { mutableStateOf("") }
    var calculatedBmi by remember { mutableStateOf<Float?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardBackground)
        ) {
            Column {
                Box(modifier = Modifier.fillMaxWidth().background(GreenPrimary).padding(16.dp)) {
                    Text(
                        "Atur Target Harian",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterEnd).size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Pemilih Mode: Manual atau Otomatis (BMI)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BackgroundLight, RoundedCornerShape(12.dp))
                            .padding(4.dp)
                    ) {
                        listOf("Manual", "Otomatis (BMI)").forEachIndexed { index, title ->
                            val isSelected = selectedMode == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) GreenPrimary else Color.Transparent)
                                    .clickable { selectedMode = index }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else TextGray
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (selectedMode == 0) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BackgroundLight),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                GoalEditableRow("Kalori", calInput, { calInput = it }, "kkal", OrangeCalories)
                                Spacer(modifier = Modifier.height(12.dp))
                                GoalEditableRow("Gula", sugInput, { sugInput = it }, "g", RedSugar)
                                Spacer(modifier = Modifier.height(12.dp))
                                GoalEditableRow("Natrium", sodInput, { sodInput = it }, "mg", GreenPrimary)
                                Spacer(modifier = Modifier.height(12.dp))
                                GoalEditableRow("Lemak", fatInput, { fatInput = it }, "g", YellowFat)
                            }
                        }
                    } else {
                        // Mode Otomatis (BMI)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(true to "Pria", false to "Wanita").forEach { (maleOption, label) ->
                                val active = isMale == maleOption
                                OutlinedButton(
                                    onClick = { isMale = maleOption },
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (active) GreenPrimary else Color.White,
                                        contentColor = if (active) Color.White else TextDarkGray
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GreenPrimary),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = ageInput,
                            onValueChange = { ageInput = it },
                            label = { Text("Umur (Tahun)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GreenPrimary,
                                focusedLabelColor = GreenPrimary,
                                cursorColor = GreenPrimary
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = weightInput,
                                onValueChange = { weightInput = it },
                                label = { Text("Berat (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GreenPrimary,
                                    focusedLabelColor = GreenPrimary,
                                    cursorColor = GreenPrimary
                                )
                            )
                            OutlinedTextField(
                                value = heightInput,
                                onValueChange = { heightInput = it },
                                label = { Text("Tinggi (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GreenPrimary,
                                    focusedLabelColor = GreenPrimary,
                                    cursorColor = GreenPrimary
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val ageVal = ageInput.toIntOrNull()
                        val weightVal = weightInput.toFloatOrNull()
                        val heightVal = heightInput.toFloatOrNull()
                        val canCalculate = ageVal != null && ageVal > 0 &&
                            weightVal != null && weightVal > 0f &&
                            heightVal != null && heightVal > 0f

                        OutlinedButton(
                            onClick = {
                                if (ageVal != null && weightVal != null && heightVal != null) {
                                    val heightMeters = heightVal / 100f
                                    calculatedBmi = weightVal / (heightMeters * heightMeters)
                                    val bmr = if (isMale) {
                                        (10f * weightVal) + (6.25f * heightVal) - (5f * ageVal) + 5f
                                    } else {
                                        (10f * weightVal) + (6.25f * heightVal) - (5f * ageVal) - 161f
                                    }
                                    val autoCalories = (bmr * 1.2f).toInt()
                                    val autoFat = ((autoCalories * 0.25f) / 9f).toInt()
                                    calInput = autoCalories.toString()
                                    fatInput = autoFat.toString()
                                    sugInput = "50"
                                    sodInput = "2000"
                                }
                            },
                            enabled = canCalculate,
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (canCalculate) GreenPrimary else Color.LightGray
                            )
                        ) {
                            Text(
                                "Hitung Target dari BMI",
                                color = if (canCalculate) GreenPrimary else Color.Gray,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        calculatedBmi?.let { bmi ->
                            val bmiRounded = ((bmi * 10f).toInt() / 10f).toString()
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = BackgroundLight),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        "BMI: $bmiRounded • Target Terhitung:",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = GreenPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Kalori: $calInput kkal", fontSize = 12.sp, color = TextDarkGray)
                                        Text("Lemak: $fatInput g", fontSize = 12.sp, color = TextDarkGray)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Gula: $sugInput g", fontSize = 12.sp, color = TextDarkGray)
                                        Text("Natrium: $sodInput mg", fontSize = 12.sp, color = TextDarkGray)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            val updatedGoal = DailyGoal(
                                maxCalories = calInput.toIntOrNull() ?: currentGoal.maxCalories,
                                maxSugarGrams = sugInput.toFloatOrNull() ?: currentGoal.maxSugarGrams,
                                maxNatriumMg = sodInput.toFloatOrNull() ?: currentGoal.maxNatriumMg,
                                maxFatGrams = fatInput.toFloatOrNull() ?: currentGoal.maxFatGrams
                            )
                            onSave(updatedGoal)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                        shape = CircleShape,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Selesai", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 32.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun GoalEditableRow(label: String, value: String, onValueChange: (String) -> Unit, unit: String, labelColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().background(CardBackground, RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(labelColor).padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center, color = Color.Black),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        )
        Box(modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(DividerColor).padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(unit, color = TextDarkGray, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun MacroRowExpanded(label: String, current: Float, max: Float, unit: String, color: Color) {
    val progress = if (max > 0) (current / max).coerceIn(0f, 1f) else 0f
    val currentStr = if (current % 1 == 0f) current.toInt().toString() else current.toString()
    val maxStr = if (max % 1 == 0f) max.toInt().toString() else max.toString()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(end = 4.dp), maxLines = 1)
            Text(text = "$currentStr / $maxStr $unit", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(color.copy(alpha = 0.2f))) {
            Box(modifier = Modifier.fillMaxWidth(fraction = progress).height(8.dp).clip(CircleShape).background(color))
        }
    }
}