package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Settings: docs/decisions/2026-12-15-today-opens-the-settings-destinations.md
// The codes on screen are already stored. This test does not convert a unit.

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
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.MainActivity
import com.sarmad.mealin.R
import com.sarmad.mealin.settings.clearInstalledTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

@RunWith(AndroidJUnit4::class)
class SettingsJourneyTest {

    private val composeRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearSettingsJourney())
        .around(composeRule)

    @After
    fun close() {
        scenario?.close()
    }

    @Test
    fun unitLanguageAndThemeRemainAfterRestart() {
        launch()
        openToday()
        assertEquals("light", text(tag = "today-theme"))

        composeRule.onNodeWithTag("today-settings", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-page-settings") == "Settings" &&
                textOrEmpty(tag = "settings-height-unit") == "cm" &&
                textOrEmpty(tag = "settings-weight-unit") == "lb" &&
                textOrEmpty(tag = "settings-water-unit") == "ml" &&
                textOrEmpty(tag = "settings-theme") == "light"
        }

        openPage(tag = "settings-open-personal", title = "Personal info")
        assertEquals("MALE", text(tag = "settings-gender"))
        assertEquals("0", text(tag = "settings-age"))
        assertEquals("0", text(tag = "settings-height"))
        assertEquals("cm", text(tag = "settings-height-unit"))
        backToHub()

        openPage(tag = "settings-open-language", title = "Language")
        composeRule.onNodeWithTag("settings-language-es", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "settings-language") == "es"
        }
        backToHub()
        assertEquals("es", text(tag = "settings-language"))

        openPage(tag = "settings-open-height", title = "Height unit")
        composeRule.onNodeWithTag("settings-height-ft", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "settings-height-unit") == "ft"
        }
        backToHub()
        assertEquals("ft", text(tag = "settings-height-unit"))

        openPage(tag = "settings-open-personal", title = "Personal info")
        assertEquals("ft", text(tag = "settings-height-unit"))
        assertEquals("0", text(tag = "settings-height"))
        backToHub()

        openPage(tag = "settings-open-weight-unit", title = "Weight unit")
        composeRule.onNodeWithTag("settings-weight-kg", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "settings-weight-unit") == "kg"
        }
        backToHub()

        openPage(tag = "settings-open-weight", title = "Weight settings")
        assertEquals("kg", text(tag = "settings-weight-unit"))
        assertEquals("0", text(tag = "settings-weight-current"))
        assertEquals("0", text(tag = "settings-weight-target"))
        backToHub()

        openPage(tag = "settings-open-water", title = "Water settings")
        assertEquals("ml", text(tag = "settings-water-unit"))
        assertEquals("2000", text(tag = "settings-water-goal"))
        composeRule.onNodeWithTag("settings-water-oz", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "settings-water-unit") == "oz"
        }
        backToHub()
        assertEquals("oz", text(tag = "settings-water-unit"))

        openPage(tag = "settings-open-theme", title = "Dark mode")
        composeRule.onNodeWithTag("settings-theme-dark", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "settings-theme") == "dark"
        }
        backToHub()
        assertEquals("dark", text(tag = "settings-theme"))

        composeRule.onNodeWithTag("today-back", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-theme") == "dark" &&
                textOrEmpty(tag = "start-today-calories").isNotEmpty()
        }

        scenario?.recreate()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = "today-theme") == "dark" &&
                textOrEmpty(tag = "start-today-calories").isNotEmpty()
        }
        composeRule.onNodeWithTag("today-settings", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "settings-language") == "es" &&
                textOrEmpty(tag = "settings-height-unit") == "ft" &&
                textOrEmpty(tag = "settings-weight-unit") == "kg" &&
                textOrEmpty(tag = "settings-water-unit") == "oz" &&
                textOrEmpty(tag = "settings-theme") == "dark"
        }
        assertEquals("es", text(tag = "settings-language"))
        assertEquals("ft", text(tag = "settings-height-unit"))
        assertEquals("kg", text(tag = "settings-weight-unit"))
        assertEquals("oz", text(tag = "settings-water-unit"))
        assertEquals("dark", text(tag = "settings-theme"))
    }

    private fun launch() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java))
    }

    private fun openToday() {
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
    }

    private fun openPage(
        tag: String,
        title: String,
    ) {
        composeRule.onNodeWithTag(tag, useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "settings-page") == title
        }
    }

    private fun backToHub() {
        composeRule.onNodeWithTag("settings-back", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-page-settings") == "Settings"
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun text(tag: String): String = textOrEmpty(tag = tag)

    private fun textOrEmpty(tag: String): String {
        val nodes = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
        val node = nodes.firstOrNull() ?: return ""
        val value = node.config.getOrNull(SemanticsProperties.Text)
        return value?.joinToString(separator = "") { annotated -> annotated.text }.orEmpty()
    }
}

private class ClearSettingsJourney : TestRule {
    override fun apply(
        base: Statement,
        description: Description,
    ): Statement {
        return object : Statement() {
            override fun evaluate() {
                clear()
                try {
                    base.evaluate()
                } finally {
                    clearTheme()
                }
            }
        }
    }

    private fun clear() {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        target.deleteDatabase("user.db")
        target.deleteDatabase("water.db")
        clearTheme()
    }

    private fun clearTheme() {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        clearInstalledTheme(target)
    }
}
