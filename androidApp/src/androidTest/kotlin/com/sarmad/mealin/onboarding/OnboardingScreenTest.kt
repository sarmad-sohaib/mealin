package com.sarmad.mealin.onboarding

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The budget is already on the state. This test does not call calorieBudget.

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
class OnboardingScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<OnboardingScreenActivity>()

    @Test
    fun showsFinishedBudgetAndSendsNextIntent() {
        val state = OnboardingScreenLaunch.state
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        composeRule.onNodeWithText(
            context.getString(R.string.onboarding_budget, state.calorieBudget),
        ).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.onboarding_next)).performClick()

        check(OnboardingScreenLaunch.intents.toList() == listOf(OnboardingIntent.Next)) {
            "Expected Next. Captured ${OnboardingScreenLaunch.intents.toList()}."
        }
    }

    companion object {
        init {
            OnboardingScreenLaunch.state = OnboardingState(
                step = OnboardingStep.Finished,
                heightCm = 0,
                activityLevel = "low",
                waterTargetMillilitres = 0,
                targetWeightLb = 0.0,
                calorieBudget = 1800,
                languageCode = "en",
                saved = true,
            )
            OnboardingScreenLaunch.intents.clear()
        }
    }
}
