package com.lutfialvarop.glucode.data

import com.lutfialvarop.glucode.model.FoodRecord
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object LocalDatabase {
    private val settings = Settings()
    private const val HISTORY_KEY = "food_history_data"

    private val jsonBuilder = Json { ignoreUnknownKeys = true }

    // StateFlow agar UI langsung otomatis update (Reactive) layaknya Room Database
    private val _historyFlow = MutableStateFlow(loadHistoryFromStorage())
    val historyFlow: StateFlow<List<FoodRecord>> = _historyFlow

    private fun loadHistoryFromStorage(): List<FoodRecord> {
        val jsonString = settings.getString(HISTORY_KEY, "")
        return if (jsonString.isEmpty()) {
            emptyList()
        } else {
            try {
                jsonBuilder.decodeFromString(jsonString)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    fun addFood(food: FoodRecord) {
        val current = _historyFlow.value.toMutableList()
        current.add(0, food) // Tambahkan di urutan paling atas
        saveAndEmit(current)
    }

    fun updateFood(food: FoodRecord) {
        val current = _historyFlow.value.toMutableList()
        val index = current.indexOfFirst { it.id == food.id }
        if (index != -1) {
            current[index] = food
            saveAndEmit(current)
        }
    }

    fun deleteFood(id: String) {
        val current = _historyFlow.value.filter { it.id != id }
        saveAndEmit(current)
    }

    private fun saveAndEmit(list: List<FoodRecord>) {
        _historyFlow.value = list // Update UI secara instan
        settings.putString(HISTORY_KEY, jsonBuilder.encodeToString(list)) // Simpan ke storage HP
    }
}