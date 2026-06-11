package com.lutfialvarop.glucode.model

data class ScanResult(
    val calories: Int,
    val sugarGrams: Float,
    val natriumMg: Float,
    val fatGrams: Float,
    val recommendation: String, // Contoh: "Avoid", "Moderate", "Safe"
    val grade: String,          // Contoh: "A", "B", "C", "F"
    val details: String         // Penjelasan panjang dari AI
)