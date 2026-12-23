package com.sarmad.mealin.foodlog

// Ranking: docs/decisions/2026-12-02-food-search-and-meal-rows.md
// Window: docs/decisions/2026-12-23-catalog-search-pages-the-match.md

import com.sarmad.mealin.db.CatalogDatabase
import kotlin.math.ceil
import kotlin.math.floor

class SqlDelightFoodSearch(
    private val database: CatalogDatabase,
) : FoodSearchRepository {
    override fun search(
        query: String,
        offset: Int,
        limit: Int,
    ): List<FoodSearchHit> {
        val matchQuery = foodSearchMatch(query) ?: return emptyList()
        if (limit <= 0) {
            return emptyList()
        }
        val needed = offset + limit
        val chunk = maxOf(needed * 2, 20)
        val groups = LinkedHashMap<FoodSearchDedupKey, FoodSearchGroup>()
        var matchOffset = 0
        while (groups.size < needed) {
            val rows = database.searchQueries.searchRankedFoodWindow(
                normalizedQuery = foodSearchNormalized(query),
                matchQuery = matchQuery,
                limit = chunk.toLong(),
                offset = matchOffset.toLong(),
            ).executeAsList()
            if (rows.isEmpty()) {
                break
            }
            matchOffset += rows.size
            for (row in rows) {
                val key = FoodSearchDedupKey(
                    catalogGroup = if (row.userId == 9999L) 0L else row.id,
                    normalizedName = row.name.trim().lowercase(),
                    calories = sqliteRound2(row.calories),
                    protein = sqliteRound2(row.protein),
                    carbs = sqliteRound2(row.carbs),
                    fat = sqliteRound2(row.fat),
                    caloriesPerDefaultServingSize = sqliteRound2(row.caloriesPerDefaultServingSize),
                    quantity = sqliteRound2(row.quantity ?: 0.0),
                    servingSize = (row.defaultServingSize ?: "g").lowercase(),
                    gramWeight = sqliteRound2(row.gramWeight ?: 0.0),
                )
                val group = groups.getOrPut(key) { FoodSearchGroup() }
                group.add(
                    id = row.id,
                    name = row.name,
                    imageId = row.imageId,
                )
            }
            if (rows.size < chunk) {
                break
            }
        }
        return groups.values
            .drop(offset)
            .take(limit)
            .map { group -> group.hit() }
    }

    override fun firstServingId(foodId: Long): Long? {
        return database.searchQueries.firstServing(foodId = foodId).executeAsOneOrNull()
    }
}

private data class FoodSearchDedupKey(
    val catalogGroup: Long,
    val normalizedName: String,
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val caloriesPerDefaultServingSize: Double,
    val quantity: Double,
    val servingSize: String,
    val gramWeight: Double,
)

private class FoodSearchGroup {
    private var lowestId: Long? = null
    private var lowestIdWithImage: Long? = null
    private var lowestName: String = ""
    private var lowestNameWithImage: String = ""

    fun add(
        id: Long,
        name: String,
        imageId: Long?,
    ) {
        val currentLowestId = lowestId
        if (currentLowestId == null || id < currentLowestId) {
            lowestId = id
            lowestName = name
        }
        val currentLowestIdWithImage = lowestIdWithImage
        if (imageId != null && (currentLowestIdWithImage == null || id < currentLowestIdWithImage)) {
            lowestIdWithImage = id
            lowestNameWithImage = name
        }
    }

    fun hit(): FoodSearchHit {
        val id = lowestIdWithImage ?: lowestId ?: error("search group has no food")
        val name = if (lowestIdWithImage != null) lowestNameWithImage else lowestName
        return FoodSearchHit(
            id = id,
            name = name,
        )
    }
}

private fun sqliteRound2(value: Double): Double {
    val scaled = value * 100.0
    val rounded = if (scaled >= 0.0) {
        floor(scaled + 0.5)
    } else {
        ceil(scaled - 0.5)
    }
    return rounded / 100.0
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
