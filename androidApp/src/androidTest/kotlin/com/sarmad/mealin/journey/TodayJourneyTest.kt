package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The numbers on Today are the stored day. This test does not subtract them.
// Health Connect and the premium card are not on the screen.

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

@RunWith(AndroidJUnit4::class)
class TodayJourneyTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearTodayDatabases())
        .around(composeRule)

    @Test
    fun todayShowsTheStoredDayAndOpensEachPlace() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val welcome = context.getString(R.string.start_welcome)
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("start-splash").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText(welcome).fetchSemanticsNodes().isNotEmpty()
        }
        waitForText(welcome)
        composeRule.onNodeWithText(context.getString(R.string.start_guest)).performClick()
        waitForText(context.getString(R.string.start_guest_title))
        composeRule.onNodeWithText(context.getString(R.string.start_high)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            textOrEmpty(tag = "start-calories") == "2400"
        }
        composeRule.onNodeWithContentDescription(context.getString(R.string.start_minus)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            val shown = textOrEmpty(tag = "start-calories")
            shown.isNotEmpty() && shown != "2400"
        }
        val chosen = text(tag = "start-calories")
        assertNotEquals("2400", chosen)
        composeRule.onNodeWithText(context.getString(R.string.start_lets_go)).performClick()

        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = "start-today-calories") == chosen
        }
        waitForNode(tag = "today-day-strip")
        assertTrue(top(tag = "today-day-strip") < top(tag = "today-eaten"))
        assertTrue(left(tag = "today-eaten") < left(tag = "today-burned"))
        assertTrue(left(tag = "today-burned") < left(tag = "start-today-calories"))
        assertTrue(top(tag = "today-eaten") < top(tag = "today-meal-breakfast"))
        assertTrue(top(tag = "today-meal-breakfast") < top(tag = "today-meal-lunch"))
        assertTrue(top(tag = "today-meal-lunch") < top(tag = "today-meal-dinner"))
        assertTrue(top(tag = "today-meal-dinner") < top(tag = "today-meal-snacks"))
        assertTrue(top(tag = "today-meal-snacks") < top(tag = "today-open-water"))
        assertTrue(top(tag = "today-open-water") < top(tag = "today-weight-chart"))
        composeRule.onNodeWithTag("today-current-weight", useUnmergedTree = true).performScrollTo()
        assertTrue(top(tag = "today-weight-chart") < top(tag = "today-current-weight"))
        assertTrue(left(tag = "today-current-weight") < left(tag = "today-weigh-in"))

        assertEquals("0", text(tag = "today-eaten"))
        assertEquals("0", text(tag = "today-burned"))
        assertEquals(chosen, text(tag = "start-today-calories"))
        assertEquals("0", text(tag = "today-breakfast"))
        assertEquals("0", text(tag = "today-lunch"))
        assertEquals("0", text(tag = "today-dinner"))
        assertEquals("0", text(tag = "today-snacks"))
        assertEquals("0", text(tag = "today-water"))
        val weight = text(tag = "today-current-weight")
        assertTrue(weight.isNotEmpty())
        composeRule.onNodeWithText("Health Connect").assertDoesNotExist()
        composeRule.onNodeWithText("Premium").assertDoesNotExist()

        val selected = text(tag = "today-day-selected")
        assertTrue(selected.isNotEmpty())
        assertTrue(nodeCount(tag = "today-day") >= 1)
        composeRule.onAllNodesWithTag("today-day", useUnmergedTree = true)[0]
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            val next = textOrEmpty(tag = "today-day-selected")
            next.isNotEmpty() && next != selected
        }
        assertEquals(chosen, text(tag = "start-today-calories"))
        assertEquals("0", text(tag = "today-eaten"))

        openAndReturn(
            openTag = "today-settings",
            pageTag = "today-page-settings",
            pageText = "Settings",
            calories = chosen,
        )
        openAndReturn(
            openTag = "today-meal-breakfast",
            pageTag = "today-page-meal",
            pageText = "0",
            calories = chosen,
            caption = "Breakfast",
        )
        openAndReturn(
            openTag = "today-open-water",
            pageTag = "today-page-water",
            pageText = "0",
            calories = chosen,
            caption = "Water",
        )
        composeRule.onNodeWithTag("today-weigh-in", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-page-weigh-in") == "Weigh-in" &&
                textOrEmpty(tag = "today-page-weight") == weight &&
                textOrEmpty(tag = "start-today-calories").isEmpty()
        }
        composeRule.onNodeWithTag("today-back", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "start-today-calories") == chosen &&
                textOrEmpty(tag = "today-page-weigh-in").isEmpty()
        }
        assertEquals(weight, text(tag = "today-current-weight"))

        composeRule.onNodeWithTag("home-place-add").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "home-place-page-add") == "Add" &&
                textOrEmpty(tag = "start-today-calories").isEmpty()
        }
        composeRule.onNodeWithTag("home-place-today").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "start-today-calories") == chosen &&
                textOrEmpty(tag = "home-place-page-add").isEmpty()
        }
        assertEquals("0", text(tag = "today-eaten"))
        assertEquals("0", text(tag = "today-burned"))
        assertEquals("0", text(tag = "today-water"))
        composeRule.onNodeWithText("Health Connect").assertDoesNotExist()
        composeRule.onNodeWithText("Premium").assertDoesNotExist()
    }

    private fun openAndReturn(
        openTag: String,
        pageTag: String,
        pageText: String,
        calories: String,
        caption: String? = null,
    ) {
        composeRule.onNodeWithTag(openTag, useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = pageTag) == pageText && textOrEmpty(tag = "start-today-calories").isEmpty()
        }
        if (caption != null) {
            composeRule.onNodeWithText(caption).assertExists()
        }
        composeRule.onNodeWithTag("today-back", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "start-today-calories") == calories && textOrEmpty(tag = pageTag).isEmpty()
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForNode(tag: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            nodeCount(tag = tag) >= 1
        }
    }

    private fun nodeCount(tag: String): Int {
        return composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size
    }

    private fun top(tag: String): Float {
        return composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
    }

    private fun left(tag: String): Float {
        return composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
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

private class ClearTodayDatabases : TestRule {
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
