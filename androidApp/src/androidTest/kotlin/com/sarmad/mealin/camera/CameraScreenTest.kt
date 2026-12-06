package com.sarmad.mealin.camera

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// expect/actual: docs/decisions/2026-11-27-expect-actual-catalog-copy.md
// Recognizer name: docs/decisions/2026-12-06-camera-screen-shows-the-recognizer-name.md
// The food name is already on the recognizer result.
// This test does not parse JSON and it does not recompute calories.
// It does not open a camera device.

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sarmad.mealin.R
import com.sarmad.mealin.recognizer.RecognizedFood
import com.sarmad.mealin.recognizer.RecognizerResult
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val recordedPrompt = "oats and milk"

private val recordedPhoto = byteArrayOf(1, 2, 3)

@RunWith(AndroidJUnit4::class)
class CameraScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<CameraScreenActivity>()

    @Test
    fun sendsDescribeIntentAndShowsFixtureFoodName() {
        val prompt = CameraScreenLaunch.state.value.prompt
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val foodName = context.getString(R.string.camera_food_name, "Oats and milk")

        composeRule.onNodeWithText(context.getString(R.string.camera_describe)).assertIsDisplayed()
        composeRule.onNodeWithText(prompt).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.camera_scan)).assertIsDisplayed()
        composeRule.onAllNodesWithText(foodName).assertCountEquals(0)
        composeRule.onNodeWithText(context.getString(R.string.camera_analyze)).performClick()

        check(
            CameraScreenLaunch.intents.toList() == listOf(
                CameraIntent.Describe(prompt = prompt),
            ),
        ) {
            "Expected Describe for $prompt. Captured ${CameraScreenLaunch.intents.toList()}."
        }

        CameraScreenLaunch.state.value = cameraState(result = oatsAndMilk())
        composeRule.waitForIdle()

        composeRule.onNodeWithText(foodName).assertIsDisplayed()
    }

    companion object {
        init {
            CameraScreenLaunch.state.value = cameraState(result = null)
            CameraScreenLaunch.intents.clear()
        }
    }
}

private fun cameraState(result: RecognizerResult?): CameraState {
    return CameraState(
        prompt = recordedPrompt,
        photo = recordedPhoto,
        result = result,
    )
}

private fun oatsAndMilk(): RecognizerResult {
    return RecognizerResult.Foods(
        combinedName = "Oats and milk",
        rows = listOf(
            RecognizedFood(
                name = "Oats",
                caloriesPer100g = 100f,
                proteinPer100g = 17f,
                fatPer100g = 7f,
                carbsPer100g = 66f,
                grams = 40f,
            ),
        ),
    )
}
