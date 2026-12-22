package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Name search: docs/decisions/2026-12-19-open-food-facts-name-search-is-separate.md
// The opened name is the stored product. This test does not calculate calories.
// The recorded body is local. This test does not call Open Food Facts.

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

private const val mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"

private const val oatMilkSearchBody =
    """{"count":1,"page":1,"page_size":10,"products":[{"code":"012345678905","product_name":"Oat milk","brands":"Oats Co","categories":"Drinks","product_quantity":250,"product_quantity_unit":"g","serving_quantity":100,"serving_quantity_unit":"ml","nutriments":{"energy-kcal":45,"proteins":1.0,"carbohydrates":6.5,"fat":1.5,"fiber":0.5,"saturated-fat":0.5,"trans-fat":0.25,"calcium":120.0,"iron":0.25,"magnesium":10.0,"potassium":40.0,"zinc":0.5,"vitamin-a":1.0,"vitamin-b6":0.5,"vitamin-c":2.0,"vitamin-d":0.25,"vitamin-e":0.5,"vitamin-k":0.25,"omega-3":0.25,"omega-6":0.5}}]}"""

@RunWith(AndroidJUnit4::class)
class OpenFoodFactsJourneyTest {

    private val composeRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearOpenFoodFactsDatabases())
        .around(composeRule)

    @After
    fun close() {
        scenario?.close()
    }

    @Test
    fun recordedProductSavesAsACustomFoodAndLogs() {
        launch(body = oatMilkSearchBody)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        openAdd()
        composeRule.onNodeWithTag("add-query").performTextInput("banana medium 7 8 long")
        composeRule.onNodeWithTag("add-search", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithText(mediumBananaName).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add-query").performTextInput(" oat milk")
        composeRule.onNodeWithTag("add-off-search", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            textOrEmpty(tag = "add-off-hit") == "Oat milk"
        }
        assertEquals(0, nodeCount(tag = "add-off-offline"))
        composeRule.onNodeWithTag("add-off-hit", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "add-food-name") == "Oat milk"
        }
        composeRule.onNodeWithTag("add-log", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "add-logged-calories").isNotEmpty()
        }
        val logged = text(tag = "add-logged-calories")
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

    @Test
    fun offlineSearchKeepsCatalogResultsAndAsksForAConnection() {
        launch(body = null)
        openAdd()
        composeRule.onNodeWithTag("add-query").performTextInput("banana medium 7 8 long")
        composeRule.onNodeWithTag("add-search", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithText(mediumBananaName).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add-off-search", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "add-off-offline") == "Open Food Facts needs a connection"
        }
        assertTrue(
            composeRule.onAllNodesWithText(mediumBananaName).fetchSemanticsNodes().isNotEmpty(),
        )
        assertEquals(0, nodeCount(tag = "add-off-hit"))
    }

    private fun launch(body: String?) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("mealin.off.local", true)
            if (body != null) {
                putExtra("mealin.off.body", body)
            }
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

private class ClearOpenFoodFactsDatabases : TestRule {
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
