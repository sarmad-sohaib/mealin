package com.sarmad.mealin.recipes

// List path: docs/decisions/2026-11-30-recipe-list-calls-filtered-page.md
// HTTP: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md

import com.sarmad.mealin.seam.RemoteBody
import com.sarmad.mealin.seam.readJson
import io.ktor.client.HttpClient
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// recipes_filter_paginated sends time_max only when the value is below this.
private const val timeMaxSentBelow = 1470

class RecipeStore(
    private val baseUrl: String,
    private val http: HttpClient,
) {
    private val recipeState = MutableStateFlow(RecipeState())
    val state: StateFlow<RecipeState> = recipeState.asStateFlow()

    suspend fun apply(intent: RecipeIntent) {
        when (intent) {
            is RecipeIntent.LoadList -> loadList(intent.query)
            RecipeIntent.LoadFilters -> loadFilters()
            is RecipeIntent.LoadDetail -> loadDetail(intent.id)
        }
    }

    private suspend fun loadList(query: RecipeQuery) {
        when (val body = http.readJson<RecipeListBody>(listUrl(query))) {
            is RemoteBody.Decoded -> {
                recipeState.value = recipeState.value.copy(
                    list = body.value.toRecipePage(),
                    error = null,
                )
            }
            is RemoteBody.Failed -> {
                recipeState.value = recipeState.value.copy(error = body.code)
            }
        }
    }

    private suspend fun loadFilters() {
        when (val body = http.readJson<RecipeFiltersBody>(recipeUrl("recipe_filters"))) {
            is RemoteBody.Decoded -> {
                recipeState.value = recipeState.value.copy(
                    filters = body.value.toRecipeFilters(),
                    error = null,
                )
            }
            is RemoteBody.Failed -> {
                recipeState.value = recipeState.value.copy(error = body.code)
            }
        }
    }

    private suspend fun loadDetail(id: Int) {
        when (val body = http.readJson<RecipeDetailBody>(recipeUrl("recipes/$id"))) {
            is RemoteBody.Decoded -> {
                recipeState.value = recipeState.value.copy(
                    detail = body.value.toRecipeDetail(),
                    error = null,
                )
            }
            is RemoteBody.Failed -> {
                recipeState.value = recipeState.value.copy(error = body.code)
            }
        }
    }

    private fun listUrl(query: RecipeQuery): String {
        return recipeUrl(
            path = "recipes_filter_paginated",
            parameters = listParameters(query),
        )
    }

    private fun recipeUrl(
        path: String,
        parameters: List<Pair<String, String>> = emptyList(),
    ): String {
        val builder = URLBuilder(baseUrl.trimEnd('/'))
        builder.appendPathSegments(path.split('/').filter { segment -> segment.isNotEmpty() })
        parameters.forEach { (name, value) ->
            builder.parameters.append(name, value)
        }
        return builder.buildString()
    }
}

private fun listParameters(query: RecipeQuery): List<Pair<String, String>> {
    return buildList {
        query.query?.let { text -> add("query" to text) }
        query.countries.forEach { country ->
            add("country" to country.substringBeforeLast(':'))
        }
        query.dietTypes.forEach { dietType ->
            add("dietType" to dietType)
        }
        query.categories.forEach { category ->
            add("category" to category)
        }
        add("page" to query.page.toString())
        add("results_per_page" to query.resultsPerPage.toString())
        query.caloriesMin?.let { caloriesMin -> add("calories_min" to caloriesMin.toString()) }
        query.caloriesMax?.let { caloriesMax -> add("calories_max" to caloriesMax.toString()) }
        query.timeMin?.let { timeMin -> add("time_min" to timeMin.toString()) }
        val timeMax = query.timeMax
        if (timeMax != null && timeMax < timeMaxSentBelow) {
            add("time_max" to timeMax.toString())
        }
    }
}
