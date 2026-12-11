package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// The opened name is the catalog row or the stored product. This test does not calculate calories.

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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

private const val mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"

private const val catalogCode = "000000000002"

private const val networkCode = "012345678905"

private const val oatMilkBody =
    """{"code":"012345678905","status":1,"product":{"product_name":"Oat milk","brands":"Oats Co","categories":"Drinks","image_url":"https://example.test/oat.jpg","product_quantity":"250","product_quantity_unit":"g","serving_quantity":"100","serving_quantity_unit":"ml","nutriments":{"energy-kcal":45,"proteins":1.0,"carbohydrates":6.5,"fat":1.5,"fiber":0.5,"saturated-fat":0.5,"trans-fat":0.25,"calcium":120.0,"iron":0.25,"magnesium":10.0,"potassium":40.0,"zinc":0.5,"vitamin-a":1.0,"vitamin-b6":0.5,"vitamin-c":2.0,"vitamin-d":0.25,"vitamin-e":0.5,"vitamin-k":0.25,"omega-3":0.25,"omega-6":0.5}}}"""

@RunWith(AndroidJUnit4::class)
class BarcodeJourneyTest {

    private val composeRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearBarcodeDatabases())
        .around(composeRule)

    @After
    fun close() {
        scenario?.close()
    }

    @Test
    fun catalogHitOpensTheFoodWithoutTheNetwork() {
        launch(code = catalogCode, stamp = true, body = null)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        openAdd()
        openScanner()
        composeRule.onNodeWithTag("barcode-scan", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            textOrEmpty(tag = "barcode-food-name") == mediumBananaName
        }
        assertEquals(0, nodeCount(tag = "barcode-failure"))
        composeRule.onNodeWithTag("barcode-log", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "barcode-logged-calories").isNotEmpty()
        }
        val logged = text(tag = "barcode-logged-calories")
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
    fun missingCodeUsesTheRecordedProductAndLogsIt() {
        launch(code = networkCode, stamp = false, body = oatMilkBody)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val budget = openAdd()
        openScanner()
        composeRule.onNodeWithTag("barcode-scan", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            textOrEmpty(tag = "barcode-food-name") == "Oat milk"
        }
        composeRule.onNodeWithTag("barcode-log", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "barcode-logged-calories").isNotEmpty()
        }
        val logged = text(tag = "barcode-logged-calories")
        assertTrue(logged.endsWith(" kcal"))
        composeRule.onNodeWithTag("barcode-back", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "home-place-page-add") == "Add"
        }
        composeRule.onNodeWithTag("add-tab-my-foods", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "add-shelf") == "My foods" &&
                textOrEmpty(tag = "my-food-name") == "Oat milk"
        }

        composeRule.onNodeWithTag("home-place-today").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "today-breakfast") != "0" &&
                textOrEmpty(tag = "start-today-calories") != budget
        }
        val breakfast = text(tag = "today-breakfast")
        assertEquals(context.getString(R.string.food_kcal, breakfast.toFloat()), logged)
        assertEquals(breakfast, text(tag = "today-eaten"))
        assertNotEquals(budget, text(tag = "start-today-calories"))
    }

    private fun launch(
        code: String,
        stamp: Boolean,
        body: String?,
    ) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("mealin.barcode.code", code)
            putExtra("mealin.barcode.stamp", stamp)
            if (body != null) {
                putExtra("mealin.barcode.body", body)
            }
        }
        scenario = ActivityScenario.launch(intent)
    }

    private fun openAdd(): String {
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
        val budget = text(tag = "start-today-calories")
        composeRule.onNodeWithTag("home-place-add").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "home-place-page-add") == "Add"
        }
        return budget
    }

    private fun openScanner() {
        composeRule.onNodeWithTag("barcode-open", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "barcode-title") == "Barcode" &&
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

private class ClearBarcodeDatabases : TestRule {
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
