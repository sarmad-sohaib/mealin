package com.sarmad.mealin.recipes

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class RecipeListBody(
    @SerialName("status_code") val statusCode: Boolean,
    val message: String,
    val response: RecipeListResponseBody,
)

@Serializable
internal data class RecipeListResponseBody(
    @SerialName("total_rows") val totalRows: Int,
    val page: Int,
    @SerialName("results_per_page") val resultsPerPage: Int,
    val rows: List<RecipeRowBody>,
)

@Serializable
internal data class RecipeRowBody(
    val id: Int,
    val title: String,
    val time: Int,
    val calories: Float,
    val bookmarkState: Int = 0,
    @SerialName("image_url") val imageUrl: String,
)

@Serializable
internal data class RecipeFiltersBody(
    @SerialName("status_code") val statusCode: Boolean,
    val message: String,
    val response: RecipeFilterChoicesBody,
)

@Serializable
internal data class RecipeFilterChoicesBody(
    val categories: List<String>,
    val dietTypes: List<String>,
    val countries: Map<String, String>,
    val timeRange: List<Int>,
    val caloriesRange: List<Int>,
)

@Serializable
internal data class RecipeDetailBody(
    @SerialName("status_code") val statusCode: Boolean,
    val message: String,
    val response: RecipeDetailResponseBody,
)

@Serializable
internal data class RecipeDetailResponseBody(
    val id: Int,
    val title: String,
    val category: String,
    val time: Int,
    val procedures: List<String>,
    val notes: List<String>,
    val dietType: List<String>,
    val ingredients: List<String>,
    @SerialName("serving_size") val servingSize: String,
    @SerialName("servings_per_recipe") val servingsPerRecipe: String,
    val calories: Int,
    @SerialName("calories_from_fat") val caloriesFromFat: Int,
    @SerialName("total_fat") val totalFat: Int,
    @SerialName("saturated_fat") val saturatedFat: Int,
    val cholesterol: Int,
    val sodium: Int,
    @SerialName("total_carbohydrates") val totalCarbohydrates: Int,
    @SerialName("dietary_fiber") val dietaryFiber: Int,
    val sugars: Int,
    val protein: Int,
    @SerialName("vitamin_a") val vitaminA: Int,
    @SerialName("vitamin_c") val vitaminC: Int,
    val calcium: Int,
    val iron: Int,
    val countries: List<String>,
    val difficulty: Int,
    @SerialName("image_url") val imageUrl: String,
)

internal fun RecipeListBody.toRecipePage(): RecipePage {
    return RecipePage(
        totalRows = response.totalRows,
        page = response.page,
        resultsPerPage = response.resultsPerPage,
        recipes = response.rows.map { row -> row.toRecipeSummary() },
    )
}

internal fun RecipeRowBody.toRecipeSummary(): RecipeSummary {
    return RecipeSummary(
        id = id,
        title = title,
        time = time,
        calories = calories,
        imageUrl = imageUrl,
    )
}

internal fun RecipeFiltersBody.toRecipeFilters(): RecipeFilters {
    return RecipeFilters(
        categories = response.categories,
        dietTypes = response.dietTypes,
        countries = response.countries,
        timeRange = response.timeRange,
        caloriesRange = response.caloriesRange,
    )
}

internal fun RecipeDetailBody.toRecipeDetail(): RecipeDetail {
    val detail = response
    return RecipeDetail(
        id = detail.id,
        title = detail.title,
        category = detail.category,
        time = detail.time,
        procedures = detail.procedures,
        notes = detail.notes,
        dietType = detail.dietType,
        ingredients = detail.ingredients,
        servingSize = detail.servingSize,
        servingsPerRecipe = detail.servingsPerRecipe,
        calories = detail.calories,
        caloriesFromFat = detail.caloriesFromFat,
        totalFat = detail.totalFat,
        saturatedFat = detail.saturatedFat,
        cholesterol = detail.cholesterol,
        sodium = detail.sodium,
        totalCarbohydrates = detail.totalCarbohydrates,
        dietaryFiber = detail.dietaryFiber,
        sugars = detail.sugars,
        protein = detail.protein,
        vitaminA = detail.vitaminA,
        vitaminC = detail.vitaminC,
        calcium = detail.calcium,
        iron = detail.iron,
        countries = detail.countries,
        difficulty = detail.difficulty,
        imageUrl = detail.imageUrl,
    )
}
