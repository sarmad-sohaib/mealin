package com.sarmad.mealin.foodlog

// Ranking: docs/decisions/2026-12-02-food-search-and-meal-rows.md

import com.sarmad.mealin.db.CatalogDatabase

class SqlDelightFoodSearch(
    private val database: CatalogDatabase,
) : FoodSearchRepository {
    override fun search(
        query: String,
        offset: Int,
        limit: Int,
    ): List<FoodSearchHit> {
        val matchQuery = foodSearchMatch(query) ?: return emptyList()
        return database.searchQueries.searchFoodPage(
            normalizedQuery = foodSearchNormalized(query),
            matchQuery = matchQuery,
            limit = limit.toLong(),
            offset = offset.toLong(),
        ).executeAsList().map { row ->
            FoodSearchHit(
                id = row.id,
                name = row.name,
            )
        }
    }

    override fun firstServingId(foodId: Long): Long? {
        return database.searchQueries.firstServing(foodId = foodId).executeAsOneOrNull()
    }
}

private val searchableToken = Regex("[\\p{L}\\p{N}]+")

private fun foodSearchMatch(query: String): String? {
    val tokens = foodSearchTokens(query)
    if (tokens.isEmpty()) {
        return null
    }
    return tokens.joinToString(separator = " ") { token ->
        "\"$token*\""
    }
}

private fun foodSearchNormalized(query: String): String {
    return foodSearchTokens(query).joinToString(separator = " ")
}

private fun foodSearchTokens(query: String): List<String> {
    return searchableToken
        .findAll(query.trim().lowercase())
        .map { match -> match.value }
        .toList()
}
