package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The budget, the meal, and the water on screen are already stored.
// This test does not subtract calories or add a container size.

import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.MainActivity
import com.sarmad.mealin.R
import org.junit.After
import org.junit.Assert.assertEquals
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
class FirstDayJourneyTest {

    private val composeRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearFirstDayDatabases())
        .around(composeRule)

    @After
    fun close() {
        scenario?.close()
    }

    @Test
    fun firstDayKeepsTheBudgetMealAndWater() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val welcome = context.getString(R.string.start_welcome)
        launch()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            nodeExists(tag = "start-splash") || textExists(text = welcome)
        }
        assertTrue(nodeExists(tag = "start-splash"))
        waitForText(welcome)
        composeRule.onNodeWithText(context.getString(R.string.start_start_now)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.start_guest)).assertIsDisplayed()
        composeRule.onNodeWithText("Language").assertDoesNotExist()

        composeRule.onNodeWithText(context.getString(R.string.start_start_now)).performClick()
        waitForText(context.getString(R.string.start_part))
        composeRule.onNodeWithText(context.getString(R.string.start_part_title)).assertIsDisplayed()
        waitForText("Set up your profile details")
        composeRule.onNodeWithText(context.getString(R.string.start_guest_title)).assertDoesNotExist()
        composeRule.onNodeWithText("Language").assertDoesNotExist()
        waitForTag(tag = "profile-gender", value = "Male")
        composeRule.onNodeWithText(context.getString(R.string.onboarding_next)).performClick()

        waitForTag(tag = "profile-part", value = "PART 2")
        waitForText("What's your main goal?")
        composeRule.onNodeWithTag("profile-part").assertDoesNotExist()
        composeRule.onNodeWithTag("goal-lose").performClick()
        waitForNode(tag = "goal-next")
        composeRule.onNodeWithTag("goal-next").performClick()

        waitForTag(tag = "goal-target-title", value = "What is your target weight?")
        composeRule.onNodeWithTag("goal-next").performClick()
        waitForText("How fast you want to reach your goal?")
        composeRule.onNodeWithTag("goal-next").performClick()
        waitForText("It's totally achievable!")
        composeRule.onNodeWithTag("goal-next").performClick()

        waitForTag(tag = "goal-part", value = "PART 3")
        waitForTag(tag = "plan-activity-title", value = "Moderately Active", timeoutMillis = 12_000)
        composeRule.onNodeWithTag("plan-next").performClick()

        waitForText("How many meals do you have per day?")
        waitForTag(tag = "plan-meal-count", value = "3 Meals / Day")
        composeRule.onNodeWithTag("plan-next").performClick()

        waitForText("What best describes the quality of your meals?")
        waitForTag(tag = "plan-diet-title", value = "Balanced-ish")
        composeRule.onNodeWithTag("plan-next").performClick()

        waitForNode(tag = "plan-early")
        composeRule.onNodeWithTag("plan-next").performClick()

        waitForTag(tag = "plan-part", value = "PART 4", timeoutMillis = 8_000)
        composeRule.onNodeWithTag("plan-part-title").assertTextEquals("GET YOUR PLAN")
        waitForTag(tag = "plan-beat", value = "500K+", timeoutMillis = 12_000)
        waitForTag(tag = "plan-beat", value = "24/7", timeoutMillis = 8_000)
        waitForTag(tag = "plan-beat", value = "4.5+", timeoutMillis = 8_000)
        waitForNode(tag = "plan-budget", timeoutMillis = 8_000)
        val budget = text(tag = "plan-budget")
        assertTrue(budget.isNotEmpty())
        assertTrue(text(tag = "plan-water").isNotEmpty())
        assertTrue(text(tag = "plan-duration").isNotEmpty())
        composeRule.onNodeWithTag("plan-open", useUnmergedTree = true)
            .performScrollTo()
            .performClick()

        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = "start-today-calories") == budget
        }
        assertEquals("0", text(tag = "today-eaten"))
        assertEquals("0", text(tag = "today-water"))
        composeRule.onNodeWithText(welcome).assertDoesNotExist()
        composeRule.onNodeWithText("Language").assertDoesNotExist()

        composeRule.onNodeWithTag("home-place-add").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "home-place-page-add") == "Add"
        }
        composeRule.onNodeWithTag("add-meal-lunch", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("add-query").performTextInput("banana medium 7 8 long")
        composeRule.onNodeWithTag("add-search", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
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
            val lunch = textOrEmpty(tag = "today-lunch")
            lunch.isNotEmpty() && lunch != "0"
        }
        val lunch = text(tag = "today-lunch")
        assertEquals(context.getString(R.string.food_kcal, lunch.toFloat()), logged)
        assertEquals(lunch, text(tag = "today-eaten"))
        val shown = text(tag = "start-today-calories")
        assertTrue(shown.isNotEmpty())

        composeRule.onNodeWithTag("today-open-water", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-page-water") == "0" &&
                textOrEmpty(tag = "start-today-calories").isEmpty()
        }
        composeRule.onNodeWithText(context.getString(R.string.water_log))
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            val amount = textOrEmpty(tag = "today-page-water")
            amount.isNotEmpty() && amount != "0"
        }
        val water = text(tag = "today-page-water")
        composeRule.onNodeWithTag("today-back", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-water") == water &&
                textOrEmpty(tag = "water-consumed").isEmpty() &&
                textOrEmpty(tag = "start-today-calories") == shown
        }

        forceStop()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = "today-lunch") == lunch &&
                textOrEmpty(tag = "today-water") == water &&
                textOrEmpty(tag = "start-today-calories") == shown
        }
        assertEquals(lunch, text(tag = "today-eaten"))
        assertEquals(shown, text(tag = "start-today-calories"))
        assertEquals(water, text(tag = "today-water"))
        composeRule.onNodeWithText(welcome).assertDoesNotExist()
        composeRule.onNodeWithText("Language").assertDoesNotExist()
    }

    private fun launch() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(context, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        scenario = ActivityScenario.launch(intent)
    }

    private fun forceStop() {
        scenario?.close()
        scenario = null
        launch()
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textExists(text = text)
        }
    }

    private fun waitForNode(
        tag: String,
        timeoutMillis: Long = 8_000,
    ) {
        composeRule.waitUntil(timeoutMillis = timeoutMillis) {
            nodeExists(tag = tag)
        }
    }

    private fun waitForTag(
        tag: String,
        value: String,
        timeoutMillis: Long = 8_000,
    ) {
        composeRule.waitUntil(timeoutMillis = timeoutMillis) {
            textOrEmpty(tag = tag) == value
        }
    }

    private fun textExists(text: String): Boolean {
        return composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private fun nodeExists(tag: String): Boolean {
        return composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun text(tag: String): String = textOrEmpty(tag = tag)

    private fun textOrEmpty(tag: String): String {
        val nodes = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
        val node = nodes.firstOrNull() ?: return ""
        val value = node.config.getOrNull(SemanticsProperties.Text)
        return value?.joinToString(separator = "") { annotated -> annotated.text }.orEmpty()
    }
}

private class ClearFirstDayDatabases : TestRule {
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
