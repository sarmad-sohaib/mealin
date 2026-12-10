package com.sarmad.mealin.foodlog

// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md

data class FoodSearchHit(
    val id: Long,
    val name: String,
)

interface FoodSearchRepository {
    fun search(
        query: String,
        offset: Int,
        limit: Int,
    ): List<FoodSearchHit>

    fun firstServingId(foodId: Long): Long?
}
