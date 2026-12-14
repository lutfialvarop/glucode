package com.lutfialvarop.glucode.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lutfialvarop.glucode.data.LocalDatabase
import com.lutfialvarop.glucode.model.FoodRecord
import com.lutfialvarop.glucode.theme.*
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.random.Random // Import Random bawaan Kotlin Multiplatform

@Composable
fun CreateCardDialog(onDismiss: () -> Unit) {
    // STATE: Menyimpan data input user sementara
    var foodNameInput by remember { mutableStateOf("") }
    var caloriesInput by remember { mutableStateOf("") }
    var sugarInput by remember { mutableStateOf("") }
    var natriumInput by remember { mutableStateOf("") }
    var fatInput by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false) // Agar dialog bisa mengikuti lebar kustom
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()), // Tambahkan scroll untuk jaga-jaga layar kecil
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column {
                // Header Pop Up Hijau
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GreenPrimary)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Text("Tambah Makanan", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White, modifier = Modifier.align(Alignment.CenterStart))
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterEnd).size(24.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White)
                    }
                }

                // Body Pop Up
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {

                    // --- Bagian Pertama: "Nama Makanan" ---
                    InputGroupCard(
                        label = "Nama Makanan",
                        fields = listOf(
                            InputFieldData(
                                value = foodNameInput,
                                onValueChange = { foodNameInput = it },
                                placeholder = "Masukkan nama makanan..."
                            )
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // --- Bagian Kedua: "Informasi Gizi" ---
                    InputGroupCard(
                        label = "Informasi Gizi",
                        fields = listOf(
                            InputFieldData(
                                value = caloriesInput,
                                onValueChange = { caloriesInput = it },
                                placeholder = "Kalori (kkal)...",
                                keyboardType = KeyboardType.Number
                            ),
                            InputFieldData(
                                value = sugarInput,
                                onValueChange = { sugarInput = it },
                                placeholder = "Gula (g)...",
                                keyboardType = KeyboardType.Number
                            ),
                            InputFieldData(
                                value = natriumInput,
                                onValueChange = { natriumInput = it },
                                placeholder = "Natrium (mg)...",
                                keyboardType = KeyboardType.Number
                            ),
                            InputFieldData(
                                value = fatInput,
                                onValueChange = { fatInput = it },
                                placeholder = "Lemak (g)...",
                                keyboardType = KeyboardType.Number
                            )
                        )
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Tombol Simpan
                    Button(
                        onClick = {
                            val now = kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
                            val monthNames = listOf(
                                "Januari", "Februari", "Maret", "April", "Mei", "Juni",
                                "Juli", "Agustus", "September", "Oktober", "November", "Desember"
                            )
                            val todayDateString = "${now.date.day} ${monthNames[now.date.month.ordinal]} ${now.date.year}"
                            val currentTimeString = "${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}"

                            val newFood = FoodRecord(
                                id = Random.nextLong(0, Long.MAX_VALUE).toString(), // Gunakan Random Kotlin murni
                                name = foodNameInput.ifEmpty { "Makanan Tanpa Nama" },
                                calories = caloriesInput.toIntOrNull() ?: 0,
                                fatGrams = fatInput.toFloatOrNull() ?: 0f,
                                sugarGrams = sugarInput.toFloatOrNull() ?: 0f,
                                natriumMg = natriumInput.toFloatOrNull() ?: 0f,
                                date = todayDateString,
                                time = currentTimeString,
                                isFavorite = false
                            )

                            // Simpan ke Database Lokal
                            LocalDatabase.addFood(newFood)

                            // Tutup Pop-Up
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Simpan", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

// ==========================================
// KOMPONEN HELPER INPUT FIELD KUSTOM
// ==========================================

@Composable
fun ShadedInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(Color.White, RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(text = placeholder, color = Color.Gray, fontSize = 14.sp)
        }

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                color = Color.Black,
                fontSize = 14.sp
            ),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun InputGroupCard(
    label: String,
    fields: List<InputFieldData>
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            fields.forEachIndexed { index, fieldData ->
                ShadedInputField(
                    value = fieldData.value,
                    onValueChange = fieldData.onValueChange,
                    placeholder = fieldData.placeholder,
                    keyboardType = fieldData.keyboardType
                )
                if (index < fields.size - 1) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

data class InputFieldData(
    val value: String,
    val onValueChange: (String) -> Unit,
    val placeholder: String,
    val keyboardType: KeyboardType = KeyboardType.Text
)