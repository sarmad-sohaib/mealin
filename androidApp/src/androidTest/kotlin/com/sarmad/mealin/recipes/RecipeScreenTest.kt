package com.sarmad.mealin.recipes

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Forkue: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
// The titles are already on the state. This test does not parse JSON and it does not call Forkue.

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.R
import com.sarmad.mealin.bookmark.BookmarkIntent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val shrimpId = "15-minute-garlic-shrimp-linguine"

@RunWith(AndroidJUnit4::class)
class RecipeScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<RecipeScreenActivity>()

    @Test
    fun showsTheListOpensSeeAllAndSendsTheCardIntent() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.onNodeWithTag("home-place-page-recipes").assertIsDisplayed()
        composeRule.onNodeWithText("Garlic Shrimp Linguine").assertIsDisplayed()
        composeRule.onNodeWithTag("recipe-see-all").performScrollTo().performClick()
        composeRule.onNodeWithTag("recipe-all-oat-bowl").assertIsDisplayed()
        composeRule.onNodeWithTag("home-place-page-recipes").assertDoesNotExist()
        composeRule.onNodeWithTag("recipe-open-$shrimpId").performScrollTo().performClick()

        check(RecipeScreenLaunch.intents.toList() == listOf(RecipeIntent.LoadCard(id = shrimpId))) {
            "Expected LoadCard. Captured ${RecipeScreenLaunch.intents.toList()}."
        }

        composeRule.onNodeWithText(context.getString(R.string.recipes_bookmark))
            .performScrollTo()
            .performClick()
        check(
            RecipeScreenLaunch.bookmarkIntents.toList() == listOf(
                BookmarkIntent.Bookmark(
                    id = shrimpId,
                    title = "Garlic Shrimp Linguine",
                ),
            ),
        ) {
            "Expected Bookmark. Captured ${RecipeScreenLaunch.bookmarkIntents.toList()}."
        }
    }

    companion object {
        init {
            RecipeScreenLaunch.state.value = listState()
            RecipeScreenLaunch.intents.clear()
            RecipeScreenLaunch.bookmarkIntents.clear()
        }
    }
}

private fun listState(): RecipeState {
    return RecipeState(
        recipes = listOf(
            RecipeSummary(
                id = shrimpId,
                title = "Garlic Shrimp Linguine",
                minutes = 25,
                imageUrl = "https://example.test/shrimp.webp",
            ),
            RecipeSummary(
                id = "oat-bowl",
                title = "Oat bowl",
                minutes = 15,
                imageUrl = null,
            ),
        ),
    )
}
