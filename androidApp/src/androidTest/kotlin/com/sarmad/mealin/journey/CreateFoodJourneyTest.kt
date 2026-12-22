package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// The shelf names are the stored rows. This test does not calculate calories.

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
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

private const val mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"
private const val createdFoodName = "Kitchen oats"
private const val createdMealName = "Tuesday bowl"

@RunWith(AndroidJUnit4::class)
class CreateFoodJourneyTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearCreateFoodDatabases())
        .around(composeRule)

    @Test
    fun createdFoodAndMealRemainOnTheirShelves() {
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
        openCreateFood()
        type(tag = "create-food-name", value = createdFoodName)
        type(tag = "create-food-calories", value = "120")
        type(tag = "create-food-protein", value = "4")
        type(tag = "create-food-carbs", value = "20")
        type(tag = "create-food-fat", value = "2")
        type(tag = "create-food-serving", value = "1")
        composeRule.onNodeWithTag("create-food-save", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "add-shelf") == "My foods" &&
                textOrEmpty(tag = "my-food-name") == createdFoodName
        }
        openCreateFood()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "create-food-title") == "Create food" &&
                textOrEmpty(tag = "create-food-name").isEmpty()
        }
        composeRule.onNodeWithTag("create-food-back", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "add-shelf") == "My foods" &&
                textOrEmpty(tag = "my-food-name") == createdFoodName
        }

        showShelf(tag = "add-tab-my-meals", title = "My meals")
        composeRule.onNodeWithTag("create-meal-open", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "create-meal-title") == "Create meal" &&
                textOrEmpty(tag = "home-place-page-add").isEmpty()
        }
        type(tag = "create-meal-name", value = createdMealName)
        type(tag = "create-meal-query", value = "banana medium 7 8 long")
        composeRule.onNodeWithTag("create-meal-search", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithText(mediumBananaName).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText(mediumBananaName)[0].performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "create-meal-food") == mediumBananaName
        }
        composeRule.onNodeWithTag("create-meal-save", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "add-shelf") == "My meals" &&
                textOrEmpty(tag = "my-meal-name") == createdMealName
        }
        composeRule.onNodeWithTag("create-meal-open", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "create-meal-title") == "Create meal" &&
                textOrEmpty(tag = "create-meal-name").isEmpty()
        }
        composeRule.onNodeWithTag("create-meal-back", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "add-shelf") == "My meals" &&
                textOrEmpty(tag = "my-meal-name") == createdMealName
        }
        showShelf(tag = "add-tab-scanned", title = "Scanned")
        assertEquals(0, nodeCount(text = createdMealName))

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = "home-place-page-add") == "Add"
        }
        composeRule.onNodeWithTag("home-place-add").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "home-place-page-add") == "Add"
        }
        showShelf(tag = "add-tab-my-foods", title = "My foods")
        assertEquals(createdFoodName, text(tag = "my-food-name"))
        showShelf(tag = "add-tab-my-meals", title = "My meals")
        assertEquals(createdMealName, text(tag = "my-meal-name"))
    }

    private fun openCreateFood() {
        showShelf(tag = "add-tab-my-foods", title = "My foods")
        composeRule.onNodeWithTag("create-food-open", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "create-food-title") == "Create food" &&
                textOrEmpty(tag = "home-place-page-add").isEmpty()
        }
    }

    private fun showShelf(
        tag: String,
        title: String,
    ) {
        composeRule.onNodeWithTag(tag, useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "add-shelf") == title
        }
    }

    private fun type(
        tag: String,
        value: String,
    ) {
        composeRule.onNodeWithTag(tag, useUnmergedTree = true)
            .performScrollTo()
            .performClick()
            .performTextInput(value)
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun nodeCount(text: String): Int {
        return composeRule.onAllNodesWithText(text).fetchSemanticsNodes().size
    }

    private fun text(tag: String): String = textOrEmpty(tag = tag)

    private fun textOrEmpty(tag: String): String {
        val nodes = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
        val node = nodes.firstOrNull() ?: return ""
        val value = node.config.getOrNull(SemanticsProperties.Text)
        return value?.joinToString(separator = "") { annotated -> annotated.text }.orEmpty()
    }
}

private class ClearCreateFoodDatabases : TestRule {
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
