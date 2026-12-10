package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The calories on the detail and on Today are the stored meal.
// This test does not calculate them.

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.MainActivity
import com.sarmad.mealin.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

private const val mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"

@RunWith(AndroidJUnit4::class)
class MealDetailJourneyTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearMealDetailDatabases())
        .around(composeRule)

    @Test
    fun mealDetailChangesTheAmountAndKeepsTheRemoval() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val welcome = context.getString(R.string.start_welcome)
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("start-splash").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText(welcome).fetchSemanticsNodes().isNotEmpty()
        }
        waitForText(welcome)
        composeRule.onNodeWithText(context.getString(R.string.start_guest)).performClick()
        waitForText(context.getString(R.string.start_guest_title))
        composeRule.onNodeWithText(context.getString(R.string.start_lets_go)).performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = "start-today-calories").isNotEmpty()
        }
        val budget = text(tag = "start-today-calories")
        assertEquals("0", text(tag = "today-eaten"))

        composeRule.onNodeWithTag("home-place-add").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "home-place-page-add") == "Add"
        }
        composeRule.onNodeWithTag("add-meal-lunch", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("add-query").performTextInput("banana medium 7 8 long")
        composeRule.onNodeWithTag("add-search", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithText(mediumBananaName).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText(mediumBananaName)[0].performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "add-food-name") == mediumBananaName
        }
        composeRule.onNodeWithTag("add-log", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "add-logged-calories").isNotEmpty()
        }
        val logged = text(tag = "add-logged-calories")
        assertTrue(logged.endsWith(" kcal"))

        composeRule.onNodeWithTag("home-place-today").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-lunch").isNotEmpty() &&
                textOrEmpty(tag = "today-lunch") != "0"
        }
        assertEquals(context.getString(R.string.food_kcal, text(tag = "today-lunch").toFloat()), logged)

        composeRule.onNodeWithTag("today-meal-lunch", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "meal-food-name") == mediumBananaName &&
                textOrEmpty(tag = "meal-food-calories") == logged &&
                textOrEmpty(tag = "start-today-calories").isEmpty()
        }
        assertEquals("1", text(tag = "meal-food-quantity"))
        composeRule.onNodeWithText("Lunch").assertExists()

        composeRule.onNodeWithTag("meal-food-more", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "meal-food-quantity") == "2" &&
                textOrEmpty(tag = "meal-food-calories").isNotEmpty() &&
                textOrEmpty(tag = "meal-food-calories") != logged
        }
        val changed = text(tag = "meal-food-calories")
        assertTrue(changed.endsWith(" kcal"))
        assertEquals(changed.removeSuffix(" kcal"), text(tag = "today-page-meal"))

        composeRule.onNodeWithTag("today-back", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-lunch") == changed.removeSuffix(" kcal") &&
                textOrEmpty(tag = "meal-food-name").isEmpty()
        }
        assertEquals(text(tag = "today-lunch"), text(tag = "today-eaten"))
        assertEquals("0", text(tag = "today-breakfast"))
        assertEquals("0", text(tag = "today-dinner"))
        assertEquals("0", text(tag = "today-snacks"))
        val remaining = text(tag = "start-today-calories")
        assertNotEquals(budget, remaining)

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = "today-lunch") == changed.removeSuffix(" kcal") &&
                textOrEmpty(tag = "start-today-calories") == remaining
        }

        composeRule.onNodeWithTag("today-meal-lunch", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "meal-food-name") == mediumBananaName &&
                textOrEmpty(tag = "meal-food-quantity") == "2" &&
                textOrEmpty(tag = "meal-food-calories") == changed
        }
        composeRule.onNodeWithTag("meal-food-remove", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "meal-food-name").isEmpty() &&
                textOrEmpty(tag = "today-page-meal") == "0"
        }
        composeRule.onNodeWithTag("today-back", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-lunch") == "0" &&
                textOrEmpty(tag = "today-eaten") == "0" &&
                textOrEmpty(tag = "start-today-calories") == budget
        }

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = "today-lunch") == "0" &&
                textOrEmpty(tag = "today-eaten") == "0" &&
                textOrEmpty(tag = "start-today-calories") == budget
        }
        assertEquals("0", text(tag = "today-breakfast"))
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun text(tag: String): String {
        return textOrEmpty(tag = tag)
    }

    private fun textOrEmpty(tag: String): String {
        val nodes = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
        val node = nodes.firstOrNull() ?: return ""
        val value = node.config.getOrNull(SemanticsProperties.Text)
        return value?.joinToString(separator = "") { annotated -> annotated.text }.orEmpty()
    }
}

private class ClearMealDetailDatabases : TestRule {
    override fun apply(
        base: Statement,
        description: Description,
    ): Statement {
        return object : Statement() {
            override fun evaluate() {
                val target = InstrumentationRegistry.getInstrumentation().targetContext
                target.deleteDatabase("user.db")
                target.deleteDatabase("water.db")
                base.evaluate()
            }
        }
    }
}
