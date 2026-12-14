package com.lutfialvarop.glucode.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lutfialvarop.glucode.data.LocalDatabase
import com.lutfialvarop.glucode.model.FoodRecord
import com.lutfialvarop.glucode.theme.*
import com.lutfialvarop.glucode.ui.components.HeaderComponent
import com.russhwolf.settings.Settings

// IMPORT LIBRARY DATETIME
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun HomeScreen(
    onNutritionCardClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSeeAllClick: () -> Unit
) {
    val settings = remember { Settings() }
    val maxCalories = settings.getInt("target_calories", 2100)
    val maxFat = settings.getInt("target_fat", 67)
    val maxSugar = settings.getInt("target_sugar", 50)
    val maxNatrium = settings.getInt("target_natrium", 2000)

    // ==========================================
    // LOGIKA WAKTU DINAMIS
    // ==========================================
    val now = kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    val monthNames = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")

    // Format: "10 Juni 2026"
    val todayDateString = "${now.dayOfMonth} ${monthNames[now.monthNumber - 1]} ${now.year}"

    // Format: "14:05" (Selalu 2 digit)
    val currentTimeString = "${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}"

    // 1. Ambil Riwayat dari Database secara Reactive
    val recentConsumptions by LocalDatabase.historyFlow.collectAsState()

    // 2. Filter HANYA untuk konsumsi hari ini (Dinamis mengikuti tanggal HP)
    val todaysConsumptions = recentConsumptions.filter { it.date == todayDateString }

    // 3. Kalkulasi Berdasarkan Hari Ini Saja
    val currentCalories = todaysConsumptions.sumOf { it.calories }
    val currentFat = todaysConsumptions.map { it.fatGrams }.sum()
    val currentSugar = todaysConsumptions.map { it.sugarGrams }.sum()
    val currentNatrium = todaysConsumptions.map { it.natriumMg }.sum()

    var itemToConsumeAgain by remember { mutableStateOf<FoodRecord?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(BackgroundLight)) {
        HeaderComponent(onProfileClick = onProfileClick)

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 20.dp, bottom = 80.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onNutritionCardClick() }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 20.dp, start = 20.dp, end = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(130.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { if (maxCalories > 0) (currentCalories.toFloat() / maxCalories).coerceIn(0f, 1f) else 0f },
                                    color = OrangeCalories,
                                    trackColor = OrangeCalories.copy(alpha = 0.2f),
                                    strokeWidth = 10.dp,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Kalori", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextDarkGray)
                                    Text("$currentCalories", fontWeight = FontWeight.Bold, fontSize = 26.sp)
                                    Text("/ $maxCalories kkal", fontSize = 12.sp, color = TextGray)
                                }
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f).height(130.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                                MacroRow("Gula", currentSugar, maxSugar.toFloat(), "g", RedSugar)
                                MacroRow("Natrium", currentNatrium, maxNatrium.toFloat(), "mg", GreenPrimary)
                                MacroRow("Lemak", currentFat, maxFat.toFloat(), "g", YellowFat)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.fillMaxWidth(), thickness = 1.dp, color = DividerColor)
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text("Ketuk untuk detail >", fontSize = 12.sp, color = TextGray, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Konsumsi Terakhir", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Lihat Semua >", color = GreenPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onSeeAllClick() })
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Tampilkan Maksimal 5 Riwayat Terakhir Saja di Beranda
            items(recentConsumptions.take(5)) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable { itemToConsumeAgain = item }
                ) {
                    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GreenPrimary)
                            Text("${item.date}, ${item.time}", fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Kalori: ${item.calories} kkal", fontSize = 14.sp, color = TextGray)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Lemak: ${item.fatGrams} g", fontSize = 14.sp, color = TextGray)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Gula: ${item.sugarGrams} g", fontSize = 14.sp, color = TextGray)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Natrium: ${item.natriumMg} mg", fontSize = 14.sp, color = TextGray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (itemToConsumeAgain != null) {
        AlertDialog(
            onDismissRequest = { itemToConsumeAgain = null },
            title = { Text("Konsumsi Ulang?", fontWeight = FontWeight.Bold, color = GreenPrimary) },
            text = { Text("Apakah Anda ingin menambahkan '${itemToConsumeAgain?.name}' ke riwayat kalori hari ini?") },
            containerColor = Color.White,
            confirmButton = {
                Button(
                    onClick = {
                        itemToConsumeAgain?.let { food ->
                            // SIMPAN PERMANEN KE DATABASE MENGGUNAKAN WAKTU SAAT INI
                            LocalDatabase.addFood(
                                food.copy(
                                    id = kotlin.random.Random.nextLong(0, Long.MAX_VALUE).toString(),
                                    date = todayDateString,       // Dinamis
                                    time = currentTimeString      // Dinamis
                                )
                            )
                        }
                        itemToConsumeAgain = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                ) { Text("Ya, Tambahkan", color = Color.White) }
            },
            dismissButton = {
                OutlinedButton(onClick = { itemToConsumeAgain = null }, border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(Color.Gray))) {
                    Text("Batal", color = Color.DarkGray)
                }
            }
        )
    }
}

@Composable
fun MacroRow(label: String, current: Float, max: Float, unit: String, color: Color) {
    val progress = if (max > 0) (current / max).coerceIn(0f, 1f) else 0f
    val currentStr = if (current % 1 == 0f) current.toInt().toString() else current.toString()
    val maxStr = if (max % 1 == 0f) max.toInt().toString() else max.toString()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(end = 4.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$currentStr / $maxStr $unit", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(color.copy(alpha = 0.2f))) {
            Box(modifier = Modifier.fillMaxWidth(fraction = progress).height(8.dp).clip(CircleShape).background(color))
        }
    }
}