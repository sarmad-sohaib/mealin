package com.sarmad.mealin.recipes

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Errors: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Forkue: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md

import com.sarmad.mealin.seam.SeamError

const val forkueBaseUrl = "https://forkue.com"

const val localForkueBaseUrl = "https://example.test"

data class RecipeSummary(
    val id: String,
    val title: String,
    val minutes: Int,
    val imageUrl: String?,
)

data class RecipeCard(
    val id: String,
    val title: String,
    val minutes: Int,
    val calories: Int,
    val ingredients: List<String>,
    val diet: List<String>,
    val url: String,
    val imageUrl: String?,
)

data class RecipeState(
    val recipes: List<RecipeSummary> = emptyList(),
    val card: RecipeCard? = null,
    val error: SeamError? = null,
)

sealed interface RecipeIntent {
    data object LoadList : RecipeIntent

    data class LoadCard(
        val id: String,
    ) : RecipeIntent
}
