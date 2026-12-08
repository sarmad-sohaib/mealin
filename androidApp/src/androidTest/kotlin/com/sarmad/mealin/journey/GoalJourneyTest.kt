package com.sarmad.mealin.journey

// Goal: docs/decisions/2026-12-07-goal-pages-stay-on-the-onboarding-store.md
// The numbers on screen are already on the goal state.
// This test does not convert pounds, compute a BMI, or call calorieBudget.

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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

@RunWith(AndroidJUnit4::class)
class GoalJourneyTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearGoalDatabases())
        .around(composeRule)

    @Test
    fun loseWeightReachesPartThreeAndBackMovesOnePage() {
        openMainGoal()
        composeRule.onNodeWithTag("goal-next").assertDoesNotExist()
        composeRule.onNodeWithTag("goal-lose-insight", useUnmergedTree = true).assertTextEquals(
            "At 26, your BMI is 25.5 (overweight). " +
                "Great choice! Losing weight can improve your energy and reduce health risks.",
        )
        composeRule.onNodeWithText("Get in Shape").assertIsDisplayed()
        composeRule.onNodeWithTag("goal-lose").performClick()
        waitForTagExists("goal-next")
        composeRule.onNodeWithTag("goal-next").performClick()

        waitForTagExists("goal-target-title")
        composeRule.onNodeWithTag("goal-target-title").assertTextEquals("What is your target weight?")
        waitForTag(tag = "goal-target-value", value = "146")
        composeRule.onNodeWithTag("goal-current-weight").assertTextEquals("172")
        composeRule.onNodeWithTag("goal-ruler").assertIsDisplayed()
        composeRule.onNodeWithTag("goal-target-plus").performClick()
        waitForTag(tag = "goal-target-value", value = "147")
        composeRule.onNodeWithTag("goal-unit-kg").performClick()
        waitForTag(tag = "goal-target-value", value = "67")
        composeRule.onNodeWithTag("goal-unit-lb").performClick()
        waitForTag(tag = "goal-target-value", value = "147")
        composeRule.onNodeWithTag("goal-next").performClick()

        waitForText("How fast you want to reach your goal?")
        composeRule.onNodeWithTag("goal-turtle").assertIsDisplayed()
        composeRule.onNodeWithTag("goal-rabbit").assertIsDisplayed()
        composeRule.onNodeWithTag("goal-pace-value").assertIsDisplayed()
        composeRule.onNodeWithTag("goal-back").performClick()
        waitForTagExists("goal-target-title")
        composeRule.onNodeWithTag("goal-target-title").assertTextEquals("What is your target weight?")
        composeRule.onNodeWithText("How fast you want to reach your goal?").assertDoesNotExist()
        composeRule.onNodeWithTag("goal-back").performClick()
        waitForText("What's your main goal?")
        composeRule.onNodeWithTag("goal-gain").performClick()
        waitForTagExists("goal-next")
        composeRule.onNodeWithTag("goal-next").performClick()
        waitForTag(tag = "goal-target-value", value = "179")
        composeRule.onNodeWithTag("goal-back").performClick()
        waitForText("What's your main goal?")
        composeRule.onNodeWithTag("goal-lose").performClick()
        waitForTagExists("goal-next")
        composeRule.onNodeWithTag("goal-next").performClick()
        waitForTag(tag = "goal-target-value", value = "146")
        composeRule.onNodeWithTag("goal-next").performClick()
        waitForText("How fast you want to reach your goal?")
        composeRule.onNodeWithTag("goal-next").performClick()

        waitForText("It's totally achievable!")
        composeRule.onNodeWithTag("goal-chart").assertIsDisplayed()
        val reach = textOrEmpty(tag = "goal-reach")
        assertTrue(reach.matches(Regex("Lose 26 lb by \\p{Lu}\\p{Ll}{2} \\d{1,2}")))
        composeRule.onNodeWithTag("goal-budget").assertTextEquals("1895")
        composeRule.onNodeWithTag("goal-next").performClick()

        waitForTagExists("goal-part")
        composeRule.onNodeWithTag("goal-part").assertTextEquals("PART 3")
        composeRule.onNodeWithTag("goal-part-title").assertTextEquals("FITNESS AND DIET")
        composeRule.onNodeWithText("It's totally achievable!").assertDoesNotExist()
        composeRule.onNodeWithText("Sedentary").assertDoesNotExist()
        composeRule.onNodeWithText("trust", substring = true, ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun maintainSkipsTargetPaceAndChart() {
        openMainGoal()
        composeRule.onNodeWithTag("goal-shape").performClick()
        waitForTagExists("goal-next")
        composeRule.onNodeWithTag("goal-next").performClick()
        waitForTagExists("goal-part")
        composeRule.onNodeWithTag("goal-part").assertTextEquals("PART 3")
        composeRule.onNodeWithTag("goal-part-title").assertTextEquals("FITNESS AND DIET")
        composeRule.onNodeWithText("What is your target weight?").assertDoesNotExist()
        composeRule.onNodeWithText("How fast you want to reach your goal?").assertDoesNotExist()
        composeRule.onNodeWithText("It's totally achievable!").assertDoesNotExist()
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

    private fun waitForTagExists(tag: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTag(
        tag: String,
        value: String,
    ) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            textOrEmpty(tag = tag) == value
        }
    }

    private fun textOrEmpty(tag: String): String {
        val nodes = composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes()
        val node = nodes.firstOrNull() ?: return ""
        val value = node.config.getOrNull(SemanticsProperties.Text)
        return value?.joinToString(separator = "") { annotated -> annotated.text }.orEmpty()
    }
}

private class ClearGoalDatabases : TestRule {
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
