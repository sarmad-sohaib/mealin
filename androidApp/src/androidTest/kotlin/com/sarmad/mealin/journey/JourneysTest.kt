package com.sarmad.mealin.journey

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The budget, the logged calories, and the recipe title are already on the store.
// These tests do not recompute them.

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.MainActivity
import com.sarmad.mealin.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JourneysTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun finishesOnboardingFromWater() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.onNodeWithText(context.getString(R.string.water_open_onboarding)).performClick()
        listOf(
            "MALE",
            "30",
            "180",
            "70 kg",
            "LooseWeight",
            "MOSTLY_SEATED",
            "lb ml cm",
            "12",
        ).forEach { label ->
            composeRule.onNodeWithText(label).performClick()
            composeRule.onNodeWithText(context.getString(R.string.onboarding_next)).performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithText(context.getString(R.string.onboarding_budget, 1369)).assertIsDisplayed()
    }

    @Test
    fun logsBananaFromWaterWhileRecipesStayOffline() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.onNodeWithText(context.getString(R.string.water_open_food)).performClick()
        composeRule.onNodeWithTag("food-query").performTextInput("banana")
        composeRule.onNodeWithText(context.getString(R.string.food_search)).performClick()
        composeRule.onNodeWithText("Banana").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.food_log)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.food_kcal, 89f)).assertIsDisplayed()
    }

    @Test
    fun bookmarkStubAppearsBeforeTheDetail() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.onNodeWithText(context.getString(R.string.water_open_bookmarks)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.bookmark_open)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.bookmark_title, "Listed oats")).assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(context.getString(R.string.bookmark_title, "Oat bowl"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }
}
