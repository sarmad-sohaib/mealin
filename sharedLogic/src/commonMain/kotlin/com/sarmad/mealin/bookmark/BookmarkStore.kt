package com.sarmad.mealin.bookmark

// Bookmark rows: docs/decisions/2026-12-06-bookmark-rows-are-user-database-version-7.md
// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Detail: docs/decisions/2026-11-30-recipe-list-calls-filtered-page.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md

import com.sarmad.mealin.recipes.RecipeDetail
import com.sarmad.mealin.recipes.RecipeIntent
import com.sarmad.mealin.recipes.RecipeStore
import com.sarmad.mealin.seam.SeamError
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BookmarkStore(
    private val bookmarks: BookmarkRepository,
    private val recipes: RecipeStore,
    private val clock: Clock,
) {
    private val bookmarkState = MutableStateFlow(
        read(
            openedId = null,
            error = null,
        ),
    )
    val state: StateFlow<BookmarkState> = bookmarkState.asStateFlow()

    suspend fun apply(intent: BookmarkIntent) {
        when (intent) {
            is BookmarkIntent.Bookmark -> bookmark(
                id = intent.id,
                title = intent.title,
            )
            is BookmarkIntent.Open -> publish(
                openedId = intent.id,
                error = bookmarkState.value.error,
            )
            is BookmarkIntent.SetBookmarked -> {
                bookmarks.setBookmarked(
                    id = intent.id,
                    isBookmarked = intent.isBookmarked,
                )
                publish(
                    openedId = bookmarkState.value.opened?.id,
                    error = bookmarkState.value.error,
                )
            }
        }
    }

    private suspend fun bookmark(
        id: Int,
        title: String?,
    ) {
        val now = clock.now().toEpochMilliseconds()
        val existing = bookmarks.bookmark(id)
        val stub = stubBookmark(
            id = id,
            title = title,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        bookmarks.upsert(stub)
        publish(
            openedId = id,
            error = null,
        )
        recipes.apply(RecipeIntent.LoadDetail(id = id))
        val recipeState = recipes.state.value
        val detail = recipeState.detail
        if (recipeState.error != null || detail == null || detail.id != id) {
            publish(
                openedId = id,
                error = recipeState.error ?: SeamError.Unreadable,
            )
            return
        }
        val current = bookmarks.bookmark(id) ?: stub
        bookmarks.upsert(
            detail.toBookmark(
                isBookmarked = current.isBookmarked,
                createdAt = current.createdAt,
                updatedAt = clock.now().toEpochMilliseconds(),
            ),
        )
        publish(
            openedId = id,
            error = null,
        )
    }

    private fun publish(
        openedId: Int?,
        error: SeamError?,
    ) {
        bookmarkState.value = read(
            openedId = openedId,
            error = error,
        )
    }

    private fun read(
        openedId: Int?,
        error: SeamError?,
    ): BookmarkState {
        return BookmarkState(
            opened = openedId?.let { id -> bookmarks.bookmark(id) },
            bookmarks = bookmarks.bookmarks(),
            bookmarkedIds = bookmarks.bookmarkedIds(),
            error = error,
        )
    }
}

private fun stubBookmark(
    id: Int,
    title: String?,
    createdAt: Long,
    updatedAt: Long,
): Bookmark {
    return Bookmark(
        id = id,
        isBookmarked = true,
        title = title,
        imageUrl = null,
        category = null,
        time = null,
        procedures = emptyList(),
        notes = emptyList(),
        dietType = emptyList(),
        servingSize = null,
        servingsPerRecipe = null,
        calories = null,
        caloriesFromFat = null,
        totalFat = null,
        saturatedFat = null,
        cholesterol = null,
        sodium = null,
        totalCarbohydrates = null,
        dietaryFiber = null,
        sugars = null,
        protein = null,
        vitaminA = null,
        vitaminC = null,
        calcium = null,
        iron = null,
        ingredients = emptyList(),
        countries = emptyList(),
        categories = null,
        difficulty = null,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

private fun RecipeDetail.toBookmark(
    isBookmarked: Boolean,
    createdAt: Long,
    updatedAt: Long,
): Bookmark {
    return Bookmark(
        id = id,
        isBookmarked = isBookmarked,
        title = title,
        imageUrl = imageUrl,
        category = category,
        time = time,
        procedures = procedures,
        notes = notes,
        dietType = dietType,
        servingSize = servingSize,
        servingsPerRecipe = servingsPerRecipe,
        calories = calories,
        caloriesFromFat = caloriesFromFat,
        totalFat = totalFat,
        saturatedFat = saturatedFat,
        cholesterol = cholesterol,
        sodium = sodium,
        totalCarbohydrates = totalCarbohydrates,
        dietaryFiber = dietaryFiber,
        sugars = sugars,
        protein = protein,
        vitaminA = vitaminA,
        vitaminC = vitaminC,
        calcium = calcium,
        iron = iron,
        ingredients = ingredients,
        countries = countries,
        categories = null,
        difficulty = difficulty,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
