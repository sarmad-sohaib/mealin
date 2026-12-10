package com.sarmad.mealin.customfood

// Shelves: docs/decisions/2026-12-09-add-food-reads-the-stored-day.md

import kotlin.test.Test
import kotlin.test.assertEquals

class FoodShelvesTest {

    @Test
    fun shelvesFollowTheStoredScanCode() {
        val shelves = foodShelves(
            foods = listOf(food(name = "Oats")),
            meals = listOf(
                meal(name = "Bowl", isScan = 0),
                meal(name = "Scan", isScan = 1),
                meal(name = "Note", isScan = 2),
            ),
        )

        assertEquals(listOf("Oats"), shelves.myFoods)
        assertEquals(listOf("Bowl"), shelves.myMeals)
        assertEquals(listOf("Scan"), shelves.scanned)
        assertEquals(listOf("Note"), shelves.described)
    }
}

private fun food(name: String): CustomFood {
    return CustomFood(
        id = 100001L,
        userId = 1L,
        name = name,
        imageId = null,
        brand = null,
        calories = 0f,
        protein = 0f,
        carbs = 0f,
        fat = 0f,
        category = null,
        upcCode = null,
        createdAt = 0L,
        updatedAt = 0L,
    )
}

private fun meal(
    name: String,
    isScan: Int,
): StoredCustomMeal {
    return StoredCustomMeal(
        id = 1L,
        mealName = name,
        mealType = "lunch",
        isScan = isScan,
        imageId = null,
        foods = emptyList(),
    )
}
