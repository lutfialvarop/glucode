package com.lutfialvarop.glucode.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarBorder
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
import com.lutfialvarop.glucode.ui.components.DetailHeader

@Composable
fun CardLibraryScreen(onBackClick: () -> Unit) {
    // 1. Tarik data langsung dari Database Lokal
    val foodRecords by LocalDatabase.historyFlow.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var foodToEdit by remember { mutableStateOf<FoodRecord?>(null) }

    val filteredData = foodRecords.filter { it.name.contains(searchQuery, ignoreCase = true) }
    val favorites = filteredData.filter { it.isFavorite }
    val othersGroupedByDate = filteredData.filter { !it.isFavorite }.groupBy { it.date }

    Column(modifier = Modifier.fillMaxSize().background(BackgroundLight)) {
        DetailHeader(title = "Riwayat Makanan", onBackClick = onBackClick, backgroundColor = GreenPrimary)

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(modifier = Modifier.height(20.dp))

            // --- KOLOM PENCARIAN ---
            Row(modifier = Modifier.fillMaxWidth().height(50.dp).background(Color.White, RoundedCornerShape(24.dp)).border(1.dp, DividerColor, RoundedCornerShape(24.dp)).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Search, contentDescription = "Cari", tint = TextGray)
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) Text("Cari catatan makanan...", color = TextGray, fontSize = 14.sp)
                    BasicTextField(value = searchQuery, onValueChange = { searchQuery = it }, modifier = Modifier.fillMaxWidth(), textStyle = LocalTextStyle.current.copy(color = Color.Black, fontSize = 14.sp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- DAFTAR MAKANAN ---
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
                if (favorites.isNotEmpty()) {
                    item { SectionTitle("Favorit") }
                    items(favorites, key = { it.id }) { food ->
                        FoodLibraryCard(
                            food = food,
                            onEditClick = { foodToEdit = food },
                            onToggleFavorite = {
                                LocalDatabase.updateFood(food.copy(isFavorite = !food.isFavorite))
                            },
                            onDeleteClick = { LocalDatabase.deleteFood(food.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }

                othersGroupedByDate.forEach { (date, foods) ->
                    item { SectionTitle(date) }
                    items(foods, key = { it.id }) { food ->
                        FoodLibraryCard(
                            food = food,
                            onEditClick = { foodToEdit = food },
                            onToggleFavorite = {
                                LocalDatabase.updateFood(food.copy(isFavorite = !food.isFavorite))
                            },
                            onDeleteClick = { LocalDatabase.deleteFood(food.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    // --- POP-UP UBAH MAKANAN ---
    foodToEdit?.let { food ->
        EditFoodDialog(
            food = food,
            onDismiss = { foodToEdit = null },
            onSave = { updatedFood ->
                LocalDatabase.updateFood(updatedFood)
                foodToEdit = null
            }
        )
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextDarkGray, modifier = Modifier.padding(bottom = 12.dp, start = 4.dp))
}

@Composable
fun FoodLibraryCard(
    food: FoodRecord,
    onEditClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(colors = CardDefaults.cardColors(containerColor = CardBackground), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(food.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Kalori: ${food.calories} kkal", fontSize = 11.sp, color = TextDarkGray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Lemak: ${food.fatGrams} g", fontSize = 11.sp, color = TextDarkGray)
                    }
                    Column {
                        Text("Gula: ${food.sugarGrams} g", fontSize = 11.sp, color = TextDarkGray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Natrium: ${food.natriumMg} mg", fontSize = 11.sp, color = TextDarkGray)
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.height(60.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Box {
                    IconButton(onClick = { expanded = true }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.MoreHoriz, contentDescription = "Menu", tint = TextGray)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(Color.White)) {
                        DropdownMenuItem(text = { Text("Ubah") }, onClick = { expanded = false; onEditClick() }, leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) })
                        DropdownMenuItem(text = { Text(if (food.isFavorite) "Hapus Favorit" else "Jadikan Favorit") }, onClick = { expanded = false; onToggleFavorite() }, leadingIcon = { Icon(if (food.isFavorite) Icons.Outlined.StarBorder else Icons.Default.Star, contentDescription = null) })
                        DropdownMenuItem(text = { Text("Hapus", color = RedSugar) }, onClick = { expanded = false; onDeleteClick() }, leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = RedSugar) })
                    }
                }
                if (food.isFavorite) Icon(Icons.Default.Star, contentDescription = "Favorit", tint = GreenPrimary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun EditFoodDialog(food: FoodRecord, onDismiss: () -> Unit, onSave: (FoodRecord) -> Unit) {
    var nameInput by remember { mutableStateOf(food.name) }
    var caloriesInput by remember { mutableStateOf(food.calories.toString()) }
    var sugarInput by remember { mutableStateOf(food.sugarGrams.toString()) }
    var natriumInput by remember { mutableStateOf(food.natriumMg.toString()) }
    var fatInput by remember { mutableStateOf(food.fatGrams.toString()) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = CardBackground)) {
            Column {
                Box(modifier = Modifier.fillMaxWidth().background(GreenPrimary).padding(16.dp)) {
                    Text("Ubah Makanan", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White, modifier = Modifier.align(Alignment.CenterStart))
                    IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterEnd).size(24.dp)) { Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White) }
                }
                Column(modifier = Modifier.padding(24.dp)) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Nama Makanan") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = caloriesInput, onValueChange = { caloriesInput = it }, label = { Text("Kalori (kkal)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        OutlinedTextField(value = sugarInput, onValueChange = { sugarInput = it }, label = { Text("Gula (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(value = natriumInput, onValueChange = { natriumInput = it }, label = { Text("Natrium (mg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = fatInput, onValueChange = { fatInput = it }, label = { Text("Lemak (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            onSave(food.copy(
                                name = nameInput,
                                calories = caloriesInput.toIntOrNull() ?: food.calories,
                                sugarGrams = sugarInput.toFloatOrNull() ?: food.sugarGrams,
                                natriumMg = natriumInput.toFloatOrNull() ?: food.natriumMg,
                                fatGrams = fatInput.toFloatOrNull() ?: food.fatGrams
                            ))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary), shape = CircleShape, modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Simpan Perubahan", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                }
            }
        }
    }
}