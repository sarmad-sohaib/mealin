package com.sarmad.mealin.recipes

// Forkue: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
// Extra card fields, including cooking steps, are ignored.

import kotlin.math.roundToInt
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal val forkueJson = Json {
    ignoreUnknownKeys = true
}

@Serializable
internal data class ForkueIndexBody(
    val recipes: List<ForkueIndexRecipeBody> = emptyList(),
)

@Serializable
internal data class ForkueIndexRecipeBody(
    val id: String,
    val name: String,
    val total: Int,
    val thumb: String? = null,
)

@Serializable
internal data class ForkueCardBody(
    val id: String,
    val name: String,
    val url: String,
    val minutes: ForkueMinutesBody,
    val diet: List<String> = emptyList(),
    val ingredients: List<String> = emptyList(),
    val nutrition: ForkueNutritionBody,
    val image: ForkueImageBody? = null,
)

@Serializable
internal data class ForkueMinutesBody(
    val total: Int,
)

@Serializable
internal data class ForkueNutritionBody(
    val calories: Double,
)

@Serializable
internal data class ForkueImageBody(
    val url: String? = null,
)

internal fun ForkueIndexBody.toSummaries(): List<RecipeSummary> {
    return recipes.map { row ->
        RecipeSummary(
            id = row.id,
            title = row.name,
            minutes = row.total,
            imageUrl = row.thumb.toForkueImage(),
        )
    }
}

internal fun ForkueCardBody.toRecipeCard(): RecipeCard {
    return RecipeCard(
        id = id,
        title = name,
        minutes = minutes.total,
        calories = nutrition.calories.roundToInt(),
        ingredients = ingredients,
        diet = diet,
        url = url,
        imageUrl = image?.url.toForkueImage(),
    )
}

internal fun String?.toForkueImage(): String? {
    val value = this?.trim().orEmpty()
    if (value.isEmpty()) {
        return null
    }
    return value
}
