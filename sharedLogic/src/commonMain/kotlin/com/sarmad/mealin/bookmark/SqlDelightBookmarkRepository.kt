package com.sarmad.mealin.bookmark

// Bookmark rows: docs/decisions/2026-12-06-bookmark-rows-are-user-database-version-7.md
// Forkue text ids: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md

import com.sarmad.mealin.db.Bookmark as BookmarkRow
import com.sarmad.mealin.db.UserDatabase

class SqlDelightBookmarkRepository(
    private val user: UserDatabase,
) : BookmarkRepository {
    override fun upsert(bookmark: Bookmark) {
        user.bookmarkQueries.upsertBookmark(
            id = bookmark.id,
            isBookmarked = bookmark.isBookmarked.toStoredFlag(),
            title = bookmark.title,
            imageUrl = bookmark.imageUrl,
            category = bookmark.category,
            time = bookmark.time?.toLong(),
            procedures = bookmark.procedures.toStoredText(),
            notes = bookmark.notes.toStoredText(),
            dietType = bookmark.dietType.toStoredText(),
            servingSize = bookmark.servingSize,
            servingsPerRecipe = bookmark.servingsPerRecipe,
            calories = bookmark.calories?.toLong(),
            caloriesFromFat = bookmark.caloriesFromFat?.toLong(),
            totalFat = bookmark.totalFat?.toLong(),
            saturatedFat = bookmark.saturatedFat?.toLong(),
            cholesterol = bookmark.cholesterol?.toLong(),
            sodium = bookmark.sodium?.toLong(),
            totalCarbohydrates = bookmark.totalCarbohydrates?.toLong(),
            dietaryFiber = bookmark.dietaryFiber?.toLong(),
            sugars = bookmark.sugars?.toLong(),
            protein = bookmark.protein?.toLong(),
            vitaminA = bookmark.vitaminA?.toLong(),
            vitaminC = bookmark.vitaminC?.toLong(),
            calcium = bookmark.calcium?.toLong(),
            iron = bookmark.iron?.toLong(),
            ingredients = bookmark.ingredients.toStoredText(),
            countries = bookmark.countries.toStoredText(),
            categories = bookmark.categories,
            difficulty = bookmark.difficulty?.toLong(),
            createdAt = bookmark.createdAt,
            updatedAt = bookmark.updatedAt,
        )
    }

    override fun bookmark(id: String): Bookmark? {
        return user.bookmarkQueries.bookmarkById(id = id)
            .executeAsOneOrNull()
            ?.toBookmark()
    }

    override fun bookmarks(): List<Bookmark> {
        return user.bookmarkQueries.bookmarked()
            .executeAsList()
            .map { row -> row.toBookmark() }
    }

    override fun bookmarkedIds(): Set<String> {
        return user.bookmarkQueries.bookmarkedIds()
            .executeAsList()
            .toSet()
    }

    override fun setBookmarked(
        id: String,
        isBookmarked: Boolean,
    ) {
        user.bookmarkQueries.setBookmarked(
            isBookmarked = isBookmarked.toStoredFlag(),
            id = id,
        )
    }
}

private fun BookmarkRow.toBookmark(): Bookmark {
    return Bookmark(
        id = id,
        isBookmarked = isBookmarked == 1L,
        title = title,
        imageUrl = imageUrl,
        category = category,
        time = time?.toInt(),
        procedures = procedures.toStoredList(),
        notes = notes.toStoredList(),
        dietType = dietType.toStoredList(),
        servingSize = servingSize,
        servingsPerRecipe = servingsPerRecipe,
        calories = calories?.toInt(),
        caloriesFromFat = caloriesFromFat?.toInt(),
        totalFat = totalFat?.toInt(),
        saturatedFat = saturatedFat?.toInt(),
        cholesterol = cholesterol?.toInt(),
        sodium = sodium?.toInt(),
        totalCarbohydrates = totalCarbohydrates?.toInt(),
        dietaryFiber = dietaryFiber?.toInt(),
        sugars = sugars?.toInt(),
        protein = protein?.toInt(),
        vitaminA = vitaminA?.toInt(),
        vitaminC = vitaminC?.toInt(),
        calcium = calcium?.toInt(),
        iron = iron?.toInt(),
        ingredients = ingredients.toStoredList(),
        countries = countries.toStoredList(),
        categories = categories,
        difficulty = difficulty?.toInt(),
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

private fun Boolean.toStoredFlag(): Long {
    return if (this) 1L else 0L
}

private fun List<String>.toStoredText(): String? {
    if (isEmpty()) {
        return null
    }
    return joinToString(separator = "\n")
}

private fun String?.toStoredList(): List<String> {
    if (isNullOrEmpty()) {
        return emptyList()
    }
    return split('\n')
}
