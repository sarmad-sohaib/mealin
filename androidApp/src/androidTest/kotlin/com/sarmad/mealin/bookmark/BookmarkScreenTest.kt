package com.sarmad.mealin.bookmark

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Opened row: docs/decisions/2026-12-06-bookmark-screen-shows-the-opened-row.md
// The title, image, time, and calories are already on the state.
// This test does not parse recipe JSON and it does not recompute calories.

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.R
import kotlin.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private val bookmarkAt = Instant.parse("2026-12-06T12:00:00Z").toEpochMilliseconds()

@RunWith(AndroidJUnit4::class)
class BookmarkScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<BookmarkScreenActivity>()

    @Test
    fun showsStubTitleThenDetailAndSendsBookmarkIntent() {
        val stub = checkNotNull(BookmarkScreenLaunch.state.value.opened)
        val detail = oatBowl()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val stubTitle = context.getString(R.string.bookmark_title, checkNotNull(stub.title))
        val detailTitle = context.getString(R.string.bookmark_title, checkNotNull(detail.title))
        val image = context.getString(R.string.bookmark_image, checkNotNull(detail.imageUrl))
        val time = context.getString(R.string.bookmark_time, checkNotNull(detail.time))
        val calories = context.getString(R.string.bookmark_calories, checkNotNull(detail.calories))

        composeRule.onNodeWithText(stubTitle).assertIsDisplayed()
        composeRule.onAllNodesWithText(detailTitle).assertCountEquals(0)
        composeRule.onAllNodesWithText(image).assertCountEquals(0)
        composeRule.onAllNodesWithText(time).assertCountEquals(0)
        composeRule.onAllNodesWithText(calories).assertCountEquals(0)
        composeRule.onNodeWithText(context.getString(R.string.bookmark_action)).performClick()

        check(
            BookmarkScreenLaunch.intents.toList() == listOf(
                BookmarkIntent.Bookmark(
                    id = stub.id,
                    title = stub.title,
                ),
            ),
        ) {
            "Expected Bookmark for ${stub.id}. Captured ${BookmarkScreenLaunch.intents.toList()}."
        }

        BookmarkScreenLaunch.state.value = bookmarkState(detail)
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText(stubTitle).assertCountEquals(0)
        composeRule.onNodeWithText(detailTitle).assertIsDisplayed()
        composeRule.onNodeWithText(image).assertIsDisplayed()
        composeRule.onNodeWithText(time).assertIsDisplayed()
        composeRule.onNodeWithText(calories).assertIsDisplayed()
    }

    companion object {
        init {
            BookmarkScreenLaunch.state.value = bookmarkState(listedOatsStub())
            BookmarkScreenLaunch.intents.clear()
        }
    }
}

private fun bookmarkState(opened: Bookmark): BookmarkState {
    return BookmarkState(
        opened = opened,
        bookmarks = listOf(opened),
        bookmarkedIds = setOf(opened.id),
        error = null,
    )
}

private fun listedOatsStub(): Bookmark {
    return Bookmark(
        id = "42",
        isBookmarked = true,
        title = "Listed oats",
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
        createdAt = bookmarkAt,
        updatedAt = bookmarkAt,
    )
}

private fun oatBowl(): Bookmark {
    return Bookmark(
        id = "42",
        isBookmarked = true,
        title = "Oat bowl",
        imageUrl = "https://example.test/oat.jpg",
        category = "Breakfast",
        time = 15,
        procedures = listOf("Boil", "Stir"),
        notes = listOf("Serve warm"),
        dietType = listOf("Vegetarian"),
        servingSize = "1 bowl",
        servingsPerRecipe = "2",
        calories = 320,
        caloriesFromFat = 40,
        totalFat = 6,
        saturatedFat = 1,
        cholesterol = 5,
        sodium = 80,
        totalCarbohydrates = 54,
        dietaryFiber = 8,
        sugars = 12,
        protein = 14,
        vitaminA = 2,
        vitaminC = 0,
        calcium = 110,
        iron = 3,
        ingredients = listOf("Oats", "Milk"),
        countries = listOf("Pakistan"),
        categories = null,
        difficulty = 1,
        createdAt = bookmarkAt,
        updatedAt = bookmarkAt,
    )
}
