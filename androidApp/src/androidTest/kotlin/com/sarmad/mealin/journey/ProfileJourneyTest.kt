package com.sarmad.mealin.journey

// Profile: docs/decisions/2026-12-07-profile-is-one-onboarding-step.md
// The numbers on screen are already on the profile state.
// This test does not convert centimetres, pounds, or a birth year.

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertDoesNotExist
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
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

@RunWith(AndroidJUnit4::class)
class ProfileJourneyTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearProfileDatabases())
        .around(composeRule)

    @Test
    fun profilePickersThenNextOpensPartTwo() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("start-splash").fetchSemanticsNodes().isNotEmpty()
        }
        waitForText(context.getString(R.string.start_welcome))
        composeRule.onNodeWithText(context.getString(R.string.start_start_now)).performClick()
        waitForText(context.getString(R.string.start_part))
        composeRule.onNodeWithText(context.getString(R.string.start_part_title)).assertIsDisplayed()

        waitForText("Set up your profile details")
        composeRule.onNodeWithText(context.getString(R.string.start_part)).assertDoesNotExist()
        composeRule.onNodeWithText("We use this information to calculate basal metabolic rate")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("profile-gender").assertTextEquals("Male")
        composeRule.onNodeWithTag("profile-age").assertTextEquals("26 Years")
        composeRule.onNodeWithTag("profile-height").assertTextEquals("175 cm")
        composeRule.onNodeWithTag("profile-weight").assertTextEquals("172 lb")
        composeRule.onNodeWithText("trust", substring = true, ignoreCase = true).assertDoesNotExist()

        composeRule.onNodeWithTag("profile-gender").performClick()
        composeRule.onNodeWithTag("profile-sheet-title").assertTextEquals("How do you identify?")
        composeRule.onNodeWithTag("profile-pick-female").performClick()
        waitForTag(tag = "profile-gender", value = "Female")
        waitForTag(tag = "profile-height", value = "162 cm")
        waitForTag(tag = "profile-weight", value = "139 lb")

        composeRule.onNodeWithTag("profile-age").performClick()
        composeRule.onNodeWithTag("profile-sheet-title").assertTextEquals("How old are you?")
        composeRule.onNodeWithTag("profile-age-plus").performClick()
        composeRule.onNodeWithTag("profile-picker-done").performClick()
        waitForTag(tag = "profile-age", value = "27 Years")

        composeRule.onNodeWithTag("profile-height").performClick()
        composeRule.onNodeWithTag("profile-sheet-title").assertTextEquals("Height")
        composeRule.onNodeWithTag("profile-height-plus").performClick()
        composeRule.onNodeWithTag("profile-picker-done").performClick()
        waitForTag(tag = "profile-height", value = "163 cm")

        composeRule.onNodeWithTag("profile-weight").performClick()
        composeRule.onNodeWithTag("profile-sheet-title").assertTextEquals("Set Weight")
        composeRule.onNodeWithTag("profile-weight-plus").performClick()
        composeRule.onNodeWithTag("profile-picker-done").performClick()
        waitForTag(tag = "profile-weight", value = "140 lb")

        composeRule.onNodeWithText(context.getString(R.string.onboarding_next)).performClick()
        composeRule.onNodeWithTag("profile-part").assertTextEquals("PART 2")
        composeRule.onNodeWithTag("profile-part-title").assertTextEquals("GOAL & FOCUS")
        composeRule.onNodeWithText("Set up your profile details").assertDoesNotExist()
        composeRule.onNodeWithText("What's your main goal?").assertDoesNotExist()
        composeRule.onNodeWithText("trust", substring = true, ignoreCase = true).assertDoesNotExist()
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

    private fun textOrEmpty(tag: String): String {
        val nodes = composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes()
        val node = nodes.firstOrNull() ?: return ""
        val value = node.config.getOrNull(SemanticsProperties.Text)
        return value?.joinToString(separator = "") { annotated -> annotated.text }.orEmpty()
    }
}

private class ClearProfileDatabases : TestRule {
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
