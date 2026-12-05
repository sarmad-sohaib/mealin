package com.sarmad.mealin.foodlog

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Row calories: docs/decisions/2026-12-05-food-row-shows-logged-calories.md
// The calories are already on the state. This test does not call getCalculatedCalories.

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
class FoodScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<FoodScreenActivity>()

    @Test
    fun showsBananaCaloriesAndSendsLogIntent() {
        val state = FoodScreenLaunch.state
        val logged = checkNotNull(state.logged)
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        composeRule.onNodeWithText(state.results.single().name).assertIsDisplayed()
        composeRule.onNodeWithText(
            context.getString(R.string.food_kcal, logged.calories),
        ).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.food_log)).performClick()

        check(
            FoodScreenLaunch.intents.toList() == listOf(
                FoodLogIntent.LogMeal(
                    mealType = "breakfast",
                    foodId = logged.foodId,
                    servingId = logged.servingId,
                    quantity = logged.quantity,
                ),
            ),
        ) {
            "Expected LogMeal. Captured ${FoodScreenLaunch.intents.toList()}."
        }
    }

    companion object {
        init {
            FoodScreenLaunch.state = FoodLogState(
                results = listOf(
                    FoodSearchHit(
                        id = 2L,
                        name = "Banana",
                    ),
                ),
                logged = LoggedFood(
                    mealId = 1L,
                    foodLogId = 1L,
                    foodId = 2L,
                    servingId = 3L,
                    quantity = 1f,
                    calories = 89f,
                    protein = 1.09f,
                    fat = 0.33f,
                    carbohydrates = 22.84f,
                ),
            )
            FoodScreenLaunch.intents.clear()
        }
    }
}
