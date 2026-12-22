package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Progress: docs/decisions/2026-12-10-progress-returns-from-the-goal-steps.md
// The weight and the goal on screen are the stored rows. This test does not convert them.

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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

@RunWith(AndroidJUnit4::class)
class ProgressJourneyTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearProgressDatabases())
        .around(composeRule)

    @Test
    fun loggedWeightAndTheGoalRemain() {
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

        composeRule.onNodeWithTag("home-place-progress").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "home-place-page-progress") == "Progress" &&
                textOrEmpty(tag = "progress-weight") == "0" &&
                textOrEmpty(tag = "progress-goal").isEmpty() &&
                textOrEmpty(tag = "start-today-calories").isEmpty()
        }

        composeRule.onNodeWithTag("progress-weight-field", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
            .performTextInput("180")
        composeRule.onNodeWithTag("progress-log", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "progress-weight") == "180"
        }

        composeRule.onNodeWithTag("progress-settings", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "progress-settings-weight") == "180" &&
                textOrEmpty(tag = "home-place-page-progress").isEmpty()
        }
        composeRule.onNodeWithTag("progress-change-goal", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            nodeCount(tag = "goal-lose") == 1
        }
        composeRule.onNodeWithTag("goal-lose").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            nodeCount(tag = "goal-next") == 1
        }
        composeRule.onNodeWithTag("goal-next").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "goal-target-value").isNotEmpty()
        }
        val target = text(tag = "goal-target-value")
        assertTrue(target.isNotEmpty())
        composeRule.onNodeWithTag("goal-next").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            nodeCount(tag = "goal-pace-value") == 1
        }
        composeRule.onNodeWithTag("goal-next").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            nodeCount(tag = "goal-budget") == 1
        }
        composeRule.onNodeWithTag("goal-next").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "home-place-page-progress") == "Progress" &&
                textOrEmpty(tag = "progress-weight") == "180" &&
                textOrEmpty(tag = "progress-goal") == "LooseWeight" &&
                textOrEmpty(tag = "progress-target") == target
        }

        composeRule.onNodeWithTag("progress-settings", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("progress-personal", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "progress-gender") == "MALE" &&
                textOrEmpty(tag = "progress-age") == "0" &&
                textOrEmpty(tag = "progress-height") == "0" &&
                textOrEmpty(tag = "progress-goal").isEmpty()
        }

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = "progress-gender") == "MALE" &&
                textOrEmpty(tag = "progress-age") == "0" &&
                textOrEmpty(tag = "progress-height") == "0"
        }
        composeRule.onNodeWithTag("progress-back", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "progress-settings-goal") == "LooseWeight" &&
                textOrEmpty(tag = "progress-settings-target") == target
        }
        composeRule.onNodeWithTag("progress-back", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "progress-weight") == "180" &&
                textOrEmpty(tag = "progress-goal") == "LooseWeight" &&
                textOrEmpty(tag = "progress-target") == target
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun nodeCount(tag: String): Int {
        return composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size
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

private class ClearProgressDatabases : TestRule {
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
