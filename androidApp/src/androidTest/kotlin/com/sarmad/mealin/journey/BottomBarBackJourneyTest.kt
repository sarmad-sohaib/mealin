package com.sarmad.mealin.journey

// Back: docs/decisions/2026-12-22-bottom-bar-back-and-tab-stacks.md
// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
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
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.MainActivity
import com.sarmad.mealin.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

@RunWith(AndroidJUnit4::class)
class BottomBarBackJourneyTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearBottomBarDatabases())
        .around(composeRule)

    @Test
    fun systemBackReturnsToTodayAndTabsKeepTheirInnerScreen() {
        val calories = openGuestToday()

        composeRule.onNodeWithTag("home-place-activities").performClick()
        waitForTag(tag = "home-place-page-activities", value = "Activities")
        Espresso.pressBack()
        waitForTag(tag = "start-today-calories", value = calories)

        composeRule.onNodeWithTag("home-place-add").performClick()
        waitForTag(tag = "home-place-page-add", value = "Add")
        Espresso.pressBack()
        waitForTag(tag = "start-today-calories", value = calories)

        composeRule.onNodeWithTag("home-place-recipes").performClick()
        waitForTag(tag = "home-place-page-recipes", value = "Recipes")
        Espresso.pressBack()
        waitForTag(tag = "start-today-calories", value = calories)

        composeRule.onNodeWithTag("home-place-progress").performClick()
        waitForTag(tag = "home-place-page-progress", value = "Progress")
        Espresso.pressBack()
        waitForTag(tag = "start-today-calories", value = calories)

        composeRule.onNodeWithTag("home-place-activities").performClick()
        waitForTag(tag = "home-place-page-activities", value = "Activities")
        composeRule.onNodeWithTag("activity-open-list", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            nodeCount(tag = "activity-choice-138") == 1 &&
                textOrEmpty(tag = "home-place-page-activities").isEmpty()
        }
        composeRule.onNodeWithTag("home-place-today").performClick()
        waitForTag(tag = "start-today-calories", value = calories)
        composeRule.onNodeWithTag("home-place-activities").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            nodeCount(tag = "activity-choice-138") == 1
        }

        composeRule.onNodeWithTag("home-place-activities").performClick()
        waitForTag(tag = "home-place-page-activities", value = "Activities")
        composeRule.onNodeWithTag("activity-open-list", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            nodeCount(tag = "activity-choice-138") == 1
        }
        Espresso.pressBack()
        waitForTag(tag = "home-place-page-activities", value = "Activities")
        Espresso.pressBack()
        waitForTag(tag = "start-today-calories", value = calories)
        assertEquals(calories, text(tag = "start-today-calories"))
    }

    @Test
    fun systemBackOnTheGoalMovesOneStep() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val welcome = context.getString(R.string.start_welcome)
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("start-splash").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText(welcome).fetchSemanticsNodes().isNotEmpty()
        }
        waitForText(welcome)
        composeRule.onNodeWithText(context.getString(R.string.start_start_now)).performClick()
        waitForText("Set up your profile details")
        composeRule.onNodeWithText(context.getString(R.string.onboarding_next)).performClick()
        waitForText("What's your main goal?")
        composeRule.onNodeWithTag("goal-lose").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("goal-next").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("goal-next").performClick()
        waitForTag(tag = "goal-target-title", value = "What is your target weight?")
        Espresso.pressBack()
        waitForText("What's your main goal?")
        composeRule.onNodeWithTag("goal-target-title").assertDoesNotExist()
        Espresso.pressBack()
        waitForText("Set up your profile details")
        composeRule.onNodeWithTag("start-splash").assertDoesNotExist()
    }

    private fun openGuestToday(): String {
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
        waitForTagExists(tag = "start-today-calories")
        return text(tag = "start-today-calories")
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTagExists(tag: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = tag).isNotEmpty()
        }
    }

    private fun waitForTag(
        tag: String,
        value: String,
    ) {
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = tag) == value
        }
    }

    private fun nodeCount(tag: String): Int {
        return composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size
    }

    private fun text(tag: String): String {
        return textOrEmpty(tag = tag)
    }

    private fun textOrEmpty(tag: String): String {
        val nodes = composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes()
        val node = nodes.firstOrNull() ?: return ""
        val value = node.config.getOrNull(SemanticsProperties.Text)
        return value?.joinToString(separator = "") { annotated -> annotated.text }.orEmpty()
    }
}

private class ClearBottomBarDatabases : TestRule {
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
