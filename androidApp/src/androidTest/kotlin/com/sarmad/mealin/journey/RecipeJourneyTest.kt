package com.sarmad.mealin.journey

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Forkue: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
// The titles and the calories are already on the store. This test does not call Forkue.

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
import com.sarmad.mealin.recipes.recipesLocalExtra
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement

private const val shrimpTitle = "Garlic Shrimp Linguine"

private const val shrimpUrl = "https://forkue.com/recipe/15-minute-garlic-shrimp-linguine/"

@RunWith(AndroidJUnit4::class)
class RecipeJourneyTest {

    private val composeRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(ClearRecipeDatabases())
        .around(composeRule)

    @After
    fun close() {
        scenario?.close()
    }

    @Test
    fun seeAllOpensTheCardAndTheBookmarkRemains() {
        launch()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        openToday()
        composeRule.onNodeWithTag("home-place-recipes").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "home-place-page-recipes") == "Recipes" &&
                textOrEmpty(tag = "recipe-row-15-minute-garlic-shrimp-linguine") == shrimpTitle &&
                textOrEmpty(tag = "recipe-minutes-15-minute-garlic-shrimp-linguine") == "25" &&
                textOrEmpty(tag = "recipe-image-15-minute-garlic-shrimp-linguine") ==
                "https://example.test/shrimp.webp" &&
                textOrEmpty(tag = "recipe-image-oat-bowl").isEmpty()
        }

        composeRule.onNodeWithTag("recipe-see-all", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "recipe-all-oat-bowl") == "Oat bowl" &&
                textOrEmpty(tag = "home-place-page-recipes").isEmpty()
        }
        composeRule.onNodeWithTag(
            "recipe-open-15-minute-garlic-shrimp-linguine",
            useUnmergedTree = true,
        )
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "recipe-calories") == "550" &&
                textOrEmpty(tag = "recipe-ingredient") == "12 oz linguine, dried" &&
                textOrEmpty(tag = "recipe-diet") == "pescatarian" &&
                textOrEmpty(tag = "recipe-credit") == context.getString(R.string.recipes_credit) &&
                textOrEmpty(tag = "recipe-url") == shrimpUrl
        }

        composeRule.onNodeWithTag("recipe-bookmark", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "recipe-saved-title") == shrimpTitle &&
                textOrEmpty(tag = "recipe-saved-calories").isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "recipe-saved-calories") == "550"
        }

        scenario?.recreate()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            textOrEmpty(tag = "recipe-saved-calories") == "550" &&
                textOrEmpty(tag = "recipe-saved-title") == shrimpTitle &&
                textOrEmpty(tag = "recipe-detail-title") == shrimpTitle
        }
        composeRule.onNodeWithTag("home-place-recipes").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            textOrEmpty(tag = "recipe-saved-title") == shrimpTitle
        }
        assertEquals(shrimpTitle, text(tag = "recipe-saved-title"))
    }

    private fun launch() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(recipesLocalExtra, true)
        }
        scenario = ActivityScenario.launch(intent)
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

private class ClearRecipeDatabases : TestRule {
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
