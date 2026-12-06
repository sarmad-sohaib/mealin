package com.sarmad.mealin.bookmark

// Bookmark rows: docs/decisions/2026-12-06-bookmark-rows-are-user-database-version-7.md
// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Errors: docs/decisions/2026-11-27-strings-stay-in-the-apps.md

import com.sarmad.mealin.seam.SeamError

data class Bookmark(
    val id: Int,
    val isBookmarked: Boolean,
    val title: String?,
    val imageUrl: String?,
    val category: String?,
    val time: Int?,
    val procedures: List<String>,
    val notes: List<String>,
    val dietType: List<String>,
    val servingSize: String?,
    val servingsPerRecipe: String?,
    val calories: Int?,
    val caloriesFromFat: Int?,
    val totalFat: Int?,
    val saturatedFat: Int?,
    val cholesterol: Int?,
    val sodium: Int?,
    val totalCarbohydrates: Int?,
    val dietaryFiber: Int?,
    val sugars: Int?,
    val protein: Int?,
    val vitaminA: Int?,
    val vitaminC: Int?,
    val calcium: Int?,
    val iron: Int?,
    val ingredients: List<String>,
    val countries: List<String>,
    val categories: String?,
    val difficulty: Int?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class BookmarkState(
    val opened: Bookmark?,
    val bookmarks: List<Bookmark>,
    val bookmarkedIds: Set<Int>,
    val error: SeamError?,
)

sealed interface BookmarkIntent {
    data class Bookmark(
        val id: Int,
        val title: String?,
    ) : BookmarkIntent

    data class Open(
        val id: Int,
    ) : BookmarkIntent

    data class SetBookmarked(
        val id: Int,
        val isBookmarked: Boolean,
    ) : BookmarkIntent
}

interface BookmarkRepository {
    fun upsert(bookmark: Bookmark)

    fun bookmark(id: Int): Bookmark?

    fun bookmarks(): List<Bookmark>

    fun bookmarkedIds(): Set<Int>

    fun setBookmarked(
        id: Int,
        isBookmarked: Boolean,
    )
}
