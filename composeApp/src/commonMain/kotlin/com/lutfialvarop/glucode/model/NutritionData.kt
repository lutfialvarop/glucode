package com.lutfialvarop.glucode.model

data class DailyGoal(
    val maxCalories: Int = 2100,
    val maxSugarGrams: Float = 50f,
    val maxNatriumMg: Float = 2000f, // Sudah diubah dari maxSodiumMg
    val maxFatGrams: Float = 67f
)

data class NutritionOverview(
    val currentCalories: Int,
    val sugarGrams: Float,
    val natriumMg: Float, // Sudah diubah dari sodiumMg
    val fatGrams: Float,
    val goal: DailyGoal
)

// Data dummy (bawaan) untuk tampilan awal
val dummyOverview = NutritionOverview(
    currentCalories = 1450,
    sugarGrams = 32f,
    natriumMg = 1200f, // Sudah diubah
    fatGrams = 45f,
    goal = DailyGoal()
)

// Data dummy riwayat konsumsi (bisa dihapus jika sudah full menggunakan LocalDatabase)
val dummyConsumptions = listOf(
    FoodRecord(
        id = "1",
        name = "Ayam Krispy",
        calories = 350,
        fatGrams = 15f,
        sugarGrams = 0f,
        natriumMg = 600f, // Sudah diubah
        date = "2 Juni 2026",
        time = "13:00"
    ),
    FoodRecord(
        id = "2",
        name = "Kopi Susu Gula Aren",
        calories = 220,
        fatGrams = 5f,
        sugarGrams = 25f,
        natriumMg = 50f, // Sudah diubah
        date = "2 Juni 2026",
        time = "09:30"
    )
)