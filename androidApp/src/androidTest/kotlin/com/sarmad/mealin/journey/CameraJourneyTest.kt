package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Camera: docs/decisions/2026-12-11-add-opens-camera-and-describe.md
// The opened name is the recognizer result. This test does not calculate calories.

import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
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

private const val oatsName = "Oats and milk"

@RunWith(AndroidJUnit4::class)
class CameraJourneyTest {

    private val composeRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearCameraDatabases())
        .around(composeRule)

    @After
    fun close() {
        scenario?.close()
    }

    @Test
    fun describeShowsTheFoodAndLogsIt() {
        launch()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        openAdd()
        openCamera(tag = "describe-open")
        composeRule.onNodeWithTag("camera-prompt", useUnmergedTree = true)
            .performScrollTo()
            .performTextInput("oats and milk")
        composeRule.onNodeWithTag("camera-analyze", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            textOrEmpty(tag = "camera-food-name") == oatsName
        }
        assertEquals(0, nodeCount(tag = "camera-failure"))
        composeRule.onNodeWithTag("camera-log", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "camera-logged-calories").isNotEmpty()
        }
        val logged = text(tag = "camera-logged-calories")
        assertTrue(logged.endsWith(" kcal"))

        composeRule.onNodeWithTag("home-place-today").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-breakfast").isNotEmpty() &&
                textOrEmpty(tag = "today-breakfast") != "0"
        }
        val breakfast = text(tag = "today-breakfast")
        assertEquals(context.getString(R.string.food_kcal, breakfast.toFloat()), logged)
        assertEquals(breakfast, text(tag = "today-eaten"))
        assertEquals("0", text(tag = "today-lunch"))
        assertEquals("0", text(tag = "today-dinner"))
        assertEquals("0", text(tag = "today-snacks"))
    }

    @Test
    fun scanSendsThePhotoAndLogsTheFood() {
        launch()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        openAdd()
        openCamera(tag = "camera-open")
        composeRule.onNodeWithTag("camera-scan", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            textOrEmpty(tag = "camera-food-name") == oatsName
        }
        assertEquals(0, nodeCount(tag = "camera-failure"))
        composeRule.onNodeWithTag("camera-log", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "camera-logged-calories").isNotEmpty()
        }
        val logged = text(tag = "camera-logged-calories")
        assertTrue(logged.endsWith(" kcal"))

        composeRule.onNodeWithTag("home-place-today").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-breakfast").isNotEmpty() &&
                textOrEmpty(tag = "today-breakfast") != "0"
        }
        val breakfast = text(tag = "today-breakfast")
        assertEquals(context.getString(R.string.food_kcal, breakfast.toFloat()), logged)
        assertEquals(breakfast, text(tag = "today-eaten"))
    }

    private fun launch() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("mealin.camera.fixed", true)
        }
        scenario = ActivityScenario.launch(intent)
    }

    private fun openAdd() {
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
            textOrEmpty(tag = "start-today-calories").isNotEmpty() &&
                textOrEmpty(tag = "today-eaten") == "0"
        }
        composeRule.onNodeWithTag("home-place-add").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "home-place-page-add") == "Add"
        }
    }

    private fun openCamera(tag: String) {
        composeRule.onNodeWithTag(tag, useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "camera-heading") == "Camera" &&
                textOrEmpty(tag = "home-place-page-add").isEmpty()
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun nodeCount(tag: String): Int {
        return composeRule.onAllNodesWithTag(tag, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .size
    }

    private fun text(tag: String): String = textOrEmpty(tag = tag)

    private fun textOrEmpty(tag: String): String {
        val nodes = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
        val node = nodes.firstOrNull() ?: return ""
        val value = node.config.getOrNull(SemanticsProperties.Text)
        return value?.joinToString(separator = "") { annotated -> annotated.text }.orEmpty()
    }
}

private class ClearCameraDatabases : TestRule {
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
