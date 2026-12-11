package com.sarmad.mealin.barcode

// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// The calories are the numbers already stored on the custom food.

import com.sarmad.mealin.foodlog.LoggedFood

interface StoredFoodLog {
    fun log(
        mealType: String,
        foodId: Long,
        servingId: Long,
        quantity: Float,
        calories: Float,
        protein: Float,
        fat: Float,
        carbohydrates: Float,
        atEpochMillis: Long,
        date: Int,
    ): LoggedFood
}
