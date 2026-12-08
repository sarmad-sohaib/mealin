package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The five places are Today, Activities, Add, Recipes, and Progress.
// Add sits between Activities and Recipes.
// The calorie number on Today is the one already on screen.
// This test does not add or clamp that number.

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.MainActivity
import com.sarmad.mealin.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

@RunWith(AndroidJUnit4::class)
class FiveTabsJourneyTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearFiveTabDatabases())
        .around(composeRule)

    @Test
    fun fivePlacesOpenAndReturnToToday() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val welcome = context.getString(R.string.start_welcome)
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("start-splash").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText(welcome).fetchSemanticsNodes().isNotEmpty()
        }
        waitForText(welcome)
        composeRule.onNodeWithTag("home-place-add").assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.start_guest)).performClick()
        waitForText(context.getString(R.string.start_guest_title))
        composeRule.onNodeWithTag("home-place-add").assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.start_lets_go)).performClick()

        waitForTag("start-today-calories")
        val calories = text("start-today-calories")
        assertTrue(calories.isNotEmpty())
        val places = listOf(
            "home-place-today",
            "home-place-activities",
            "home-place-add",
            "home-place-recipes",
            "home-place-progress",
        )
        val centers = places.map { tag -> centerX(tag) }
        centers.zipWithNext().forEach { (left, right) ->
            assertTrue(left < right)
        }

        openPlace(
            tag = "home-place-activities",
            pageTag = "home-place-page-activities",
            title = "Activities",
        )
        returnToToday(calories)
        openPlace(
            tag = "home-place-add",
            pageTag = "home-place-page-add",
            title = "Add",
        )
        returnToToday(calories)
        openPlace(
            tag = "home-place-recipes",
            pageTag = "home-place-page-recipes",
            title = "Recipes",
        )
        returnToToday(calories)
        openPlace(
            tag = "home-place-progress",
            pageTag = "home-place-page-progress",
            title = "Progress",
        )
        returnToToday(calories)
    }

    private fun openPlace(
        tag: String,
        pageTag: String,
        title: String,
    ) {
        composeRule.onNodeWithTag(tag).performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(pageTag) == title && textOrEmpty("start-today-calories").isEmpty()
        }
    }

    private fun returnToToday(calories: String) {
        composeRule.onNodeWithTag("home-place-today").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty("start-today-calories") == calories &&
                textOrEmpty("home-place-page-activities").isEmpty() &&
                textOrEmpty("home-place-page-add").isEmpty() &&
                textOrEmpty("home-place-page-recipes").isEmpty() &&
                textOrEmpty("home-place-page-progress").isEmpty()
        }
        assertEquals(calories, text("start-today-calories"))
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag).isNotEmpty()
        }
    }

    private fun centerX(tag: String): Float {
        return composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center.x
    }

    private fun text(tag: String): String {
        return textOrEmpty(tag)
    }

    private fun textOrEmpty(tag: String): String {
        val nodes = composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes()
        val node = nodes.firstOrNull() ?: return ""
        val value = node.config.getOrNull(SemanticsProperties.Text)
        return value?.joinToString(separator = "") { annotated -> annotated.text }.orEmpty()
    }
}

private class ClearFiveTabDatabases : TestRule {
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
