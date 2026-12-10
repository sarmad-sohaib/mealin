package com.sarmad.mealin.journey

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The budget, the logged calories, and the recipe title are already on the store.
// These tests do not recompute them.

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import android.content.Intent
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertEquals
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.MainActivity
import com.sarmad.mealin.R
import com.sarmad.mealin.navigation.MealRouteExtra
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"

private fun resumedMainActivity(rule: ActivityScenarioRule<MainActivity>): MainActivity {
    var activity: MainActivity? = null
    rule.scenario.onActivity { activity = it }
    return checkNotNull(activity)
}

@RunWith(AndroidJUnit4::class)
class JourneysTest {

    private val scenarioRule = ActivityScenarioRule<MainActivity>(
        Intent(
            InstrumentationRegistry.getInstrumentation().targetContext,
            MainActivity::class.java,
        ).putExtra(MealRouteExtra, "water"),
    )

    @get:Rule
    val composeRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>(
        activityRule = scenarioRule,
        activityProvider = { rule -> resumedMainActivity(rule) },
    )

    @Test
    fun finishesOnboardingFromWater() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.onNodeWithText(context.getString(R.string.water_open_onboarding))
            .performScrollTo()
            .performClick()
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
        composeRule.onNodeWithText(context.getString(R.string.water_open_food))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("food-query").performTextInput("banana medium 7 8 long")
        composeRule.onNodeWithText(context.getString(R.string.food_search)).performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithText(mediumBananaName).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(context.getString(R.string.food_log)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.food_kcal, 105f)).assertIsDisplayed()
    }

    @Test
    fun loggedWaterIsStillThereAfterRestart() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val before = consumedLabel()
        composeRule.onNodeWithText(context.getString(R.string.water_log))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        val after = consumedLabel()
        assertNotEquals(before, after)
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        assertEquals(after, consumedLabel())
    }

    private fun consumedLabel(): String {
        val node = composeRule.onNodeWithTag("water-consumed").fetchSemanticsNode()
        val text = node.config.getOrNull(SemanticsProperties.Text)
        return text?.joinToString(separator = "") { annotated -> annotated.text }.orEmpty()
    }

    @Test
    fun bookmarkStubAppearsBeforeTheDetail() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.onNodeWithText(context.getString(R.string.water_open_bookmarks))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.bookmark_open)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.bookmark_title, "Listed oats")).assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(context.getString(R.string.bookmark_title, "Oat bowl"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }
}
