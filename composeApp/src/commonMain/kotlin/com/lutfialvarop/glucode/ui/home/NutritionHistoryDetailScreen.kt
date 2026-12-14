package com.lutfialvarop.glucode.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lutfialvarop.glucode.data.LocalDatabase
import com.lutfialvarop.glucode.model.FoodRecord
import com.lutfialvarop.glucode.theme.*
import com.lutfialvarop.glucode.ui.components.DetailHeader
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun NutritionHistoryDetailScreen(
    onBackClick: () -> Unit
) {
    val foodRecords by LocalDatabase.historyFlow.collectAsState()

    val today = remember {
        kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    }
    val monthNames = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    val currentMonthStr = "${monthNames[today.month.ordinal]} ${today.year}"

    var showCurrentMonthOnly by remember { mutableStateOf(false) }

    val displayedRecords = remember(foodRecords, showCurrentMonthOnly, currentMonthStr) {
        if (showCurrentMonthOnly) {
            foodRecords.filter { it.date.endsWith(currentMonthStr) }
        } else {
            foodRecords
        }
    }

    val groupedByDate = remember(displayedRecords) {
        displayedRecords.groupBy { it.date }
    }

    val totalCalories = displayedRecords.sumOf { it.calories }
    val totalSugar = displayedRecords.sumOf { it.sugarGrams.toDouble() }.toFloat()
    val totalNatrium = displayedRecords.sumOf { it.natriumMg.toDouble() }.toFloat()
    val totalFat = displayedRecords.sumOf { it.fatGrams.toDouble() }.toFloat()

    Column(modifier = Modifier.fillMaxSize().background(BackgroundLight)) {
        DetailHeader(
            title = "Riwayat & Total Gizi",
            onBackClick = onBackClick,
            backgroundColor = GreenPrimary
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 20.dp, bottom = 40.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !showCurrentMonthOnly,
                        onClick = { showCurrentMonthOnly = false },
                        label = { Text("Semua Waktu") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = showCurrentMonthOnly,
                        onClick = { showCurrentMonthOnly = true },
                        label = { Text(currentMonthStr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            item {
                TotalNutritionSummaryCard(
                    title = if (showCurrentMonthOnly) "Total $currentMonthStr" else "Total Keseluruhan",
                    itemCount = displayedRecords.size,
                    totalCalories = totalCalories,
                    totalSugar = totalSugar,
                    totalNatrium = totalNatrium,
                    totalFat = totalFat
                )
                Spacer(modifier = Modifier.height(20.dp))
            }

            if (displayedRecords.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada riwayat makanan yang tercatat.",
                            color = TextGray,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                groupedByDate.forEach { (date, foods) ->
                    val dayCalories = foods.sumOf { it.calories }
                    item(key = "header_$date") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = date,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextDarkGray
                            )
                            Text(
                                text = "Total: $dayCalories kkal",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = GreenPrimary
                            )
                        }
                    }

                    items(foods, key = { it.id }) { food ->
                        NutritionHistoryItemCard(food = food)
                    }

                    item(key = "spacer_$date") {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TotalNutritionSummaryCard(
    title: String,
    itemCount: Int,
    totalCalories: Int,
    totalSugar: Float,
    totalNatrium: Float,
    totalFat: Float
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GreenPrimary)
                Text(
                    "$itemCount Makanan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextGray
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricTile("Kalori", "$totalCalories kkal", OrangeCalories, Modifier.weight(1f))
                SummaryMetricTile("Gula", "${formatMetricValue(totalSugar)} g", RedSugar, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricTile("Natrium", "${formatMetricValue(totalNatrium)} mg", GreenPrimary, Modifier.weight(1f))
                SummaryMetricTile("Lemak", "${formatMetricValue(totalFat)} g", YellowFat, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(label, fontSize = 11.sp, color = TextDarkGray, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun NutritionHistoryItemCard(food: FoodRecord) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = food.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.Black,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = food.time,
                    fontSize = 12.sp,
                    color = TextGray,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Kalori: ${food.calories} kkal", fontSize = 12.sp, color = TextDarkGray)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Lemak: ${formatMetricValue(food.fatGrams)} g", fontSize = 12.sp, color = TextDarkGray)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Gula: ${formatMetricValue(food.sugarGrams)} g", fontSize = 12.sp, color = TextDarkGray)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Natrium: ${formatMetricValue(food.natriumMg)} mg", fontSize = 12.sp, color = TextDarkGray)
                }
            }
        }
    }
}

private fun formatMetricValue(value: Float): String {
    val rounded = (value * 10f).toInt() / 10f
    return if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString()
}
