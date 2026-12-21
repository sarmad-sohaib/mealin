package com.sarmad.mealin.hold

// Holder: docs/decisions/2026-12-19-platform-holders-keep-the-store.md
// The apply is parked before the rotation. The same store has to publish the
// finished phase after the activity is recreated.

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StoreRotationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<StoreRotationActivity>()

    @Before
    fun resetGate() {
        RotationGate.reset()
    }

    @Test
    fun applyFinishesAfterRotation() {
        composeRule.onNodeWithTag("rotation-phase").assertTextEquals("idle")
        composeRule.onNodeWithTag("rotation-start").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { RotationGate.entered }
        composeRule.onNodeWithTag("rotation-phase").assertTextEquals("running")
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        RotationGate.release()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rotation-phase").assertTextEquals("finished")
    }
}
