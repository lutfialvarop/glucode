package com.lutfialvarop.glucode.model

import kotlinx.serialization.Serializable

@Serializable
data class FoodRecord(
    val id: String,
    val name: String,
    val calories: Int,
    val fatGrams: Float,
    val sugarGrams: Float,
    val natriumMg: Float,
    val date: String,
    val time: String,
    var isFavorite: Boolean = false
)