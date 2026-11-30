package com.sarmad.mealin.water

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The consumed total is already on the state. This test does not add container sizes.

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WaterScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<WaterScreenActivity>()

    @Test
    fun showsConsumedMillilitresAndSendsLogIntent() {
        val state = WaterScreenLaunch.state
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        composeRule.onNodeWithText(context.getString(R.string.water_consumed, state.consumedMillilitres))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.water_goal, state.goalMillilitres))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.water_remaining, state.remainingMillilitres))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.water_log)).performClick()

        check(WaterScreenLaunch.intents.toList() == listOf(WaterIntent.LogWater)) {
            "Expected LogWater. Captured ${WaterScreenLaunch.intents.toList()}."
        }
    }

    companion object {
        init {
            WaterScreenLaunch.state = WaterState(
                containers = listOf(
                    WaterContainer(
                        id = 2L,
                        name = "Small Glass",
                        millilitres = 250,
                    ),
                    WaterContainer(
                        id = 9L,
                        name = "Travel Bottle",
                        millilitres = 800,
                    ),
                ),
                selectedContainerId = 9L,
                consumedMillilitres = 1300,
                goalMillilitres = 1750,
                remainingMillilitres = 640,
            )
            WaterScreenLaunch.intents.clear()
        }
    }
}
