package com.sarmad.mealin.settings

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Water unit: docs/decisions/2026-12-06-settings-screen-shows-the-water-unit-code.md
// The oz code is already on the state. This test does not convert millilitres.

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
class SettingsScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<SettingsScreenActivity>()

    @Test
    fun showsOzAndSendsWaterUnitIntent() {
        val state = SettingsScreenLaunch.state
        val waterUnit = checkNotNull(state.waterUnit)
        val languageCode = checkNotNull(state.languageCode)
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        composeRule.onNodeWithText(context.getString(R.string.settings_water_unit, waterUnit))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_language, languageCode))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_water_unit, waterUnit))
            .performClick()

        check(
            SettingsScreenLaunch.intents.toList() == listOf(
                SettingsIntent.SetWaterUnit(unit = waterUnit),
            ),
        ) {
            "Expected SetWaterUnit for $waterUnit. Captured ${SettingsScreenLaunch.intents.toList()}."
        }
    }

    companion object {
        init {
            SettingsScreenLaunch.state = SettingsState(
                weightUnit = "lb",
                waterUnit = "oz",
                heightUnit = "cm",
                languageCode = "en",
                heightCm = 180,
                ageYears = 30,
                gender = "MALE",
                activityLevel = "MOSTLY_SEATED",
            )
            SettingsScreenLaunch.intents.clear()
        }
    }
}
