package com.sarmad.mealin.recipes

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The titles are already on the state. This test does not parse JSON and it does not bookmark.

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecipeScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<RecipeScreenActivity>()

    @Test
    fun showsListTitleSendsFilterIntentAndShowsDetailTitle() {
        val listState = RecipeScreenLaunch.state.value
        val title = checkNotNull(listState.list).recipes.single().title
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        composeRule.onNodeWithText(title).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.recipes_load_filters)).performClick()

        check(RecipeScreenLaunch.intents.toList() == listOf(RecipeIntent.LoadFilters)) {
            "Expected LoadFilters. Captured ${RecipeScreenLaunch.intents.toList()}."
        }

        RecipeScreenLaunch.state.value = detailState(title)
        composeRule.waitForIdle()
        check(RecipeScreenLaunch.state.value.detail?.title == title) {
            "Expected the detail title to be the list title."
        }
        composeRule.onNodeWithText(title).assertIsDisplayed()
    }

    companion object {
        init {
            RecipeScreenLaunch.state.value = listState()
            RecipeScreenLaunch.intents.clear()
        }
    }
}

private fun listState(): RecipeState {
    return RecipeState(
        list = RecipePage(
            totalRows = 1,
            page = 1,
            resultsPerPage = 10,
            recipes = listOf(
                RecipeSummary(
                    id = 42,
                    title = "Oat bowl",
                    time = 15,
                    calories = 320.5f,
                    imageUrl = "https://example.test/oat.jpg",
                ),
            ),
        ),
    )
}

private fun detailState(title: String): RecipeState {
    return RecipeState(
        detail = RecipeDetail(
            id = 42,
            title = title,
            category = "Breakfast",
            time = 15,
            procedures = listOf("Boil", "Stir"),
            notes = listOf("Serve warm"),
            dietType = listOf("Vegetarian"),
            ingredients = listOf("Oats", "Milk"),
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
            countries = listOf("Pakistan"),
            difficulty = 1,
            imageUrl = "https://example.test/oat.jpg",
        ),
    )
}
