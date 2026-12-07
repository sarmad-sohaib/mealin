package com.sarmad.mealin.journey

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md
// The calorie target on Today is the number already on the guest screen.
// This test does not add or clamp that number.

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.MainActivity
import com.sarmad.mealin.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

@RunWith(AndroidJUnit4::class)
class FirstLaunchTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearInstalledDatabases())
        .around(composeRule)

    @Test
    fun splashThenIntroAndStartNowOpensPartOne() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        waitForSplash()
        waitForText(context.getString(R.string.start_welcome))
        composeRule.onNodeWithText(context.getString(R.string.start_start_now)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.start_guest)).assertIsDisplayed()
        composeRule.onNodeWithText("Language").assertDoesNotExist()
        composeRule.onNodeWithText("personalized plan", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText(context.getString(R.string.start_start_now)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.start_part)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.start_part_title)).assertIsDisplayed()
        composeRule.onNodeWithText("Set up your profile details").assertDoesNotExist()
        composeRule.onNodeWithText("Language").assertDoesNotExist()
    }

    @Test
    fun guestTargetOpensTodayAndASavedProfileReturnsThere() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        waitForSplash()
        waitForText(context.getString(R.string.start_welcome))
        composeRule.onNodeWithText("Language").assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.start_guest)).performClick()

        waitForText(context.getString(R.string.start_guest_title))
        composeRule.onNodeWithTag("start-calories").assertTextEquals("1800")
        composeRule.onNodeWithText(context.getString(R.string.start_losing, 1800)).assertIsDisplayed()

        composeRule.onNodeWithText(context.getString(R.string.start_high)).performClick()
        waitForTag(tag = "start-calories", value = "2400")
        composeRule.onNodeWithText(context.getString(R.string.start_gaining, 2400)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(context.getString(R.string.start_minus)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            textOrEmpty(tag = "start-calories") != "2400" && textOrEmpty(tag = "start-calories").isNotEmpty()
        }
        val chosen = text(tag = "start-calories")
        assertNotEquals("2400", chosen)
        composeRule.onNodeWithText("maintaining weight", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText(context.getString(R.string.start_lets_go)).performClick()
        waitForText(context.getString(R.string.start_today))
        assertEquals(chosen, text(tag = "start-today-calories"))

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        waitForText(context.getString(R.string.start_today))
        assertEquals(chosen, text(tag = "start-today-calories"))
        composeRule.onNodeWithText(context.getString(R.string.start_welcome)).assertDoesNotExist()
        composeRule.onNodeWithText("Language").assertDoesNotExist()
    }

    private fun waitForSplash() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("start-splash").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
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

private class ClearInstalledDatabases : TestRule {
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
