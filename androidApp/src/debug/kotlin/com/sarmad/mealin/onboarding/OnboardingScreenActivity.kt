package com.sarmad.mealin.onboarding

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import java.util.Collections

// The instrumented test runs in the app process. This host lives in the debug
// app so ActivityScenario can open it there. It is not in the release app.
class OnboardingScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                OnboardingScreen(
                    state = OnboardingScreenLaunch.state,
                    onIntent = { intent -> OnboardingScreenLaunch.intents.add(intent) },
                )
            }
        }
    }
}

object OnboardingScreenLaunch {
    lateinit var state: OnboardingState
    val intents: MutableList<OnboardingIntent> = Collections.synchronizedList(mutableListOf())
}
