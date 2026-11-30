package com.sarmad.mealin.recipes

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Errors: docs/decisions/2026-11-27-strings-stay-in-the-apps.md

import com.sarmad.mealin.seam.SeamError

data class RecipeQuery(
    val query: String? = null,
    val categories: List<String> = emptyList(),
    val countries: List<String> = emptyList(),
    val dietTypes: List<String> = emptyList(),
    val caloriesMin: Int? = null,
    val caloriesMax: Int? = null,
    val timeMin: Int? = null,
    val timeMax: Int? = null,
    val page: Int = 1,
    val resultsPerPage: Int = 10,
)

data class RecipeSummary(
    val id: Int,
    val title: String,
    val time: Int,
    val calories: Float,
    val imageUrl: String,
)

data class RecipePage(
    val totalRows: Int,
    val page: Int,
    val resultsPerPage: Int,
    val recipes: List<RecipeSummary>,
)

data class RecipeFilters(
    val categories: List<String>,
    val dietTypes: List<String>,
    val countries: Map<String, String>,
    val timeRange: List<Int>,
    val caloriesRange: List<Int>,
)

data class RecipeDetail(
    val id: Int,
    val title: String,
    val category: String,
    val time: Int,
    val procedures: List<String>,
    val notes: List<String>,
    val dietType: List<String>,
    val ingredients: List<String>,
    val servingSize: String,
    val servingsPerRecipe: String,
    val calories: Int,
    val caloriesFromFat: Int,
    val totalFat: Int,
    val saturatedFat: Int,
    val cholesterol: Int,
    val sodium: Int,
    val totalCarbohydrates: Int,
    val dietaryFiber: Int,
    val sugars: Int,
    val protein: Int,
    val vitaminA: Int,
    val vitaminC: Int,
    val calcium: Int,
    val iron: Int,
    val countries: List<String>,
    val difficulty: Int,
    val imageUrl: String,
)

data class RecipeState(
    val list: RecipePage? = null,
    val filters: RecipeFilters? = null,
    val detail: RecipeDetail? = null,
    val error: SeamError? = null,
)

sealed interface RecipeIntent {
    data class LoadList(
        val query: RecipeQuery,
    ) : RecipeIntent

    data object LoadFilters : RecipeIntent

    data class LoadDetail(
        val id: Int,
    ) : RecipeIntent
}
