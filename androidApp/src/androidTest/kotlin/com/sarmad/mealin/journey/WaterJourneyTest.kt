package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The amount on screen is the stored water log. This test does not add container sizes.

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

private val containerNames = listOf(
    "Water Dispenser Cup",
    "Small Glass",
    "Tall Glass",
    "Large Mug",
    "Standard Water Bottle",
    "Juice Bottle",
    "Sports Bottle",
    "Large Water Bottle",
    "Travel Bottle",
)

@RunWith(AndroidJUnit4::class)
class WaterJourneyTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearWaterDatabases())
        .around(composeRule)

    @Test
    fun loggedWaterAndTheEditedContainerRemain() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val welcome = context.getString(R.string.start_welcome)
        val none = context.getString(R.string.water_consumed, 0)
        val logged = context.getString(R.string.water_consumed, 250)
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
        assertEquals("0", text(tag = "today-water"))

        composeRule.onNodeWithTag("today-open-water", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-page-water") == "0" &&
                textOrEmpty(tag = "water-consumed") == none &&
                nodeCount(tag = "water-container-1") == 1 &&
                textOrEmpty(tag = "start-today-calories").isEmpty()
        }
        composeRule.onNodeWithText("Water").assertExists()
        containerNames.forEach { name ->
            assertTrue(hasContainer(name))
        }
        (1..9).forEach { id ->
            assertEquals(1, nodeCount(tag = "water-container-$id"))
        }
        assertEquals("250", text(tag = "water-container-ml-2"))
        assertEquals("800", text(tag = "water-container-ml-9"))

        composeRule.onNodeWithText(context.getString(R.string.water_log))
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "water-consumed") == logged &&
                textOrEmpty(tag = "today-page-water") == "250"
        }

        composeRule.onNodeWithTag("water-settings", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            nodeCount(tag = "water-edit-9") == 1 &&
                textOrEmpty(tag = "today-page-water").isEmpty()
        }
        composeRule.onNodeWithTag("water-edit-9", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("water-container-size", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
            .performTextInput("810")
        composeRule.onNodeWithTag("water-save-container", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "water-container-ml-9") == "810" &&
                textOrEmpty(tag = "water-consumed") == logged &&
                textOrEmpty(tag = "today-page-water") == "250"
        }
        assertTrue(hasContainer("Travel Bottle"))
        assertEquals("250", text(tag = "water-container-ml-2"))

        composeRule.onNodeWithTag("today-back", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-water") == "250" &&
                textOrEmpty(tag = "water-consumed").isEmpty() &&
                textOrEmpty(tag = "start-today-calories").isNotEmpty()
        }

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = "today-water") == "250"
        }
        composeRule.onNodeWithTag("today-open-water", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "water-consumed") == logged &&
                textOrEmpty(tag = "water-container-ml-9") == "810" &&
                textOrEmpty(tag = "today-page-water") == "250"
        }
        assertTrue(hasContainer("Travel Bottle"))
        assertEquals("200", text(tag = "water-container-ml-1"))
    }

    private fun hasContainer(name: String): Boolean {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val plain = context.getString(R.string.water_container, name)
        val selected = context.getString(R.string.water_container_selected, name)
        return composeRule.onAllNodesWithText(plain).fetchSemanticsNodes().isNotEmpty() ||
            composeRule.onAllNodesWithText(selected).fetchSemanticsNodes().isNotEmpty()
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

private class ClearWaterDatabases : TestRule {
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
