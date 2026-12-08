package com.sarmad.mealin.journey

// Plan: docs/decisions/2026-12-08-plan-pages-stay-on-the-onboarding-store.md
// The numbers on screen are already on the plan state.
// This test does not convert pounds, adjust a date, or call calorieBudget.

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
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
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

@RunWith(AndroidJUnit4::class)
class PlanJourneyTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearPlanDatabases())
        .around(composeRule)

    @Test
    fun loseWeightWritesThePlanAndARestartReadsTheBudget() {
        openActivity(goalTag = "goal-lose")
        composeRule.onNodeWithTag("plan-activity-detail").assertTextEquals(
            "I engage in regular physical activity or exercise a few times a week.",
        )
        composeRule.onNodeWithTag("plan-next").performClick()

        waitForText("How many meals do you have per day?")
        composeRule.onNodeWithTag("plan-meal-count").assertTextEquals("3 Meals / Day")
        composeRule.onNodeWithText("Breakfast, Lunch, Dinner").assertIsDisplayed()
        composeRule.onNodeWithTag("plan-next").performClick()

        waitForText("What best describes the quality of your meals?")
        composeRule.onNodeWithTag("plan-diet-title").assertTextEquals("Balanced-ish")
        composeRule.onNodeWithTag("plan-next").performClick()

        waitForTagExists("plan-early")
        composeRule.onNodeWithTag("plan-chart").assertIsDisplayed()
        val early = text(tag = "plan-early")
        assertFalse(early.isEmpty())
        composeRule.onNodeWithTag("plan-next").performClick()

        waitForTag(tag = "plan-part", value = "PART 4", timeoutMillis = 8_000)
        composeRule.onNodeWithTag("plan-part-title").assertTextEquals("GET YOUR PLAN")
        waitForTag(tag = "plan-beat", value = "500K+", timeoutMillis = 12_000)
        waitForTag(tag = "plan-beat", value = "24/7", timeoutMillis = 8_000)
        waitForTag(tag = "plan-beat", value = "4.5+", timeoutMillis = 8_000)
        waitForTagExists("plan-budget", timeoutMillis = 8_000)
        val budget = text(tag = "plan-budget")
        assertFalse(budget.isEmpty())
        assertFalse(text(tag = "plan-water").isEmpty())
        assertFalse(text(tag = "plan-duration").isEmpty())
        assertFalse(text(tag = "plan-target").isEmpty())
        composeRule.onNodeWithText("You will reach").assertIsDisplayed()
        composeRule.onNodeWithText("GET MY PLAN").assertDoesNotExist()
        composeRule.onNodeWithText("Premium").assertDoesNotExist()
        composeRule.onNodeWithText("notification", substring = true, ignoreCase = true).assertDoesNotExist()

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        waitForText(context.getString(R.string.start_today))
        assertEquals(budget, text(tag = "start-today-calories"))
        composeRule.onNodeWithText(context.getString(R.string.start_welcome)).assertDoesNotExist()
    }

    @Test
    fun maintainSkipsPredictedWeightAndTheButtonOpensToday() {
        openActivity(goalTag = "goal-shape")
        composeRule.onNodeWithTag("plan-next").performClick()
        waitForText("How many meals do you have per day?")
        composeRule.onNodeWithTag("plan-next").performClick()
        waitForText("What best describes the quality of your meals?")
        composeRule.onNodeWithTag("plan-next").performClick()

        waitForTag(tag = "plan-part", value = "PART 3", timeoutMillis = 8_000)
        composeRule.onNodeWithTag("plan-part-title").assertTextEquals("GET YOUR PLAN")
        composeRule.onNodeWithTag("plan-early").assertDoesNotExist()
        composeRule.onNodeWithText("We predict that you'll reach").assertDoesNotExist()
        waitForTagExists("plan-budget", timeoutMillis = 20_000)
        composeRule.onNodeWithTag("plan-shape").assertTextEquals("Your shape gets better")
        val budget = text(tag = "plan-budget")
        composeRule.onNodeWithTag("plan-open").performClick()

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        waitForText(context.getString(R.string.start_today))
        assertEquals(budget, text(tag = "start-today-calories"))
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        waitForText(context.getString(R.string.start_today))
        assertEquals(budget, text(tag = "start-today-calories"))
        composeRule.onNodeWithText("Premium").assertDoesNotExist()
    }

    private fun openActivity(goalTag: String) {
        openMainGoal()
        composeRule.onNodeWithTag(goalTag).performClick()
        waitForTagExists("goal-next")
        composeRule.onNodeWithTag("goal-next").performClick()
        if (goalTag != "goal-shape") {
            waitForTagExists("goal-target-title")
            composeRule.onNodeWithTag("goal-next").performClick()
            waitForText("How fast you want to reach your goal?")
            composeRule.onNodeWithTag("goal-next").performClick()
            waitForText("It's totally achievable!")
            composeRule.onNodeWithTag("goal-next").performClick()
        }
        waitForTagExists("goal-part")
        composeRule.onNodeWithTag("goal-part").assertTextEquals("PART 3")
        waitForTag(tag = "plan-activity-title", value = "Moderately Active", timeoutMillis = 12_000)
    }

    private fun openMainGoal() {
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
        composeRule.onNodeWithTag("profile-part").assertTextEquals("PART 2")
        waitForText("What's your main goal?")
        composeRule.onNodeWithTag("profile-part").assertDoesNotExist()
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTagExists(
        tag: String,
        timeoutMillis: Long = 8_000,
    ) {
        composeRule.waitUntil(timeoutMillis = timeoutMillis) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTag(
        tag: String,
        value: String,
        timeoutMillis: Long = 8_000,
    ) {
        composeRule.waitUntil(timeoutMillis = timeoutMillis) {
            text(tag = tag) == value
        }
    }

    private fun text(tag: String): String {
        val nodes = composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes()
        val node = nodes.firstOrNull() ?: return ""
        val value = node.config.getOrNull(SemanticsProperties.Text)
        return value?.joinToString(separator = "") { annotated -> annotated.text }.orEmpty()
    }
}

private class ClearPlanDatabases : TestRule {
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
