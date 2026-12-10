package com.sarmad.mealin.customfood

// Shelves: docs/decisions/2026-12-09-add-food-reads-the-stored-day.md
// isScan 0 is a saved meal, 1 is scanned, and 2 is described.

data class FoodShelves(
    val myFoods: List<String>,
    val myMeals: List<String>,
    val scanned: List<String>,
    val described: List<String>,
)

fun foodShelves(
    foods: List<CustomFood>,
    meals: List<StoredCustomMeal>,
): FoodShelves {
    return FoodShelves(
        myFoods = foods.map { food -> food.name },
        myMeals = mealNames(meals = meals, isScan = savedMeal),
        scanned = mealNames(meals = meals, isScan = scannedMeal),
        described = mealNames(meals = meals, isScan = describedMeal),
    )
}

private fun mealNames(
    meals: List<StoredCustomMeal>,
    isScan: Int,
): List<String> {
    return meals
        .filter { meal -> meal.isScan == isScan }
        .map { meal -> meal.mealName }
}

private const val savedMeal = 0
private const val scannedMeal = 1
private const val describedMeal = 2
