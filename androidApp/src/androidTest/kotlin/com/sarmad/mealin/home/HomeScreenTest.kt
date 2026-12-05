package com.sarmad.mealin.home

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Eaten, burned, and remaining are already on the state. This test does not subtract.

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
class HomeScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<HomeScreenActivity>()

    @Test
    fun showsEatenBurnedRemainingAndSendsDayAndMealShortcut() {
        val state = HomeScreenLaunch.state
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        composeRule.onNodeWithText(context.getString(R.string.home_eaten, state.eaten))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.home_burned, state.burned))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.home_remaining, state.remaining))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.home_breakfast, state.breakfast))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.home_lunch, state.lunch))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.home_dinner, state.dinner))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.home_snacks, state.snacks))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.home_water, state.waterMillilitres))
            .assertIsDisplayed()

        composeRule.onNodeWithText(context.getString(R.string.home_show_day)).performClick()
        check(HomeScreenLaunch.intents.toList() == listOf(HomeDayIntent.ShowDay(date = state.date))) {
            "Expected ShowDay for ${state.date}. Captured ${HomeScreenLaunch.intents.toList()}."
        }

        composeRule.onNodeWithText(context.getString(R.string.home_breakfast, state.breakfast))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.home_lunch, state.lunch))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.home_dinner, state.dinner))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.home_snacks, state.snacks))
            .performClick()
        check(
            HomeScreenLaunch.mealTypes.toList() == listOf(
                "breakfast",
                "lunch",
                "dinner",
                "snack",
            ),
        ) {
            "Expected breakfast, lunch, dinner, and snack. Captured ${HomeScreenLaunch.mealTypes.toList()}."
        }
    }

    companion object {
        init {
            HomeScreenLaunch.state = HomeDayState(
                date = 0,
                eaten = 100,
                burned = 40,
                remaining = 0,
                breakfast = 0,
                lunch = 0,
                dinner = 0,
                snacks = 0,
                waterMillilitres = 0,
                proteinBudgetGrams = 0,
                carbBudgetGrams = 0,
                fatBudgetGrams = 0,
            )
            HomeScreenLaunch.intents.clear()
            HomeScreenLaunch.mealTypes.clear()
        }
    }
}
