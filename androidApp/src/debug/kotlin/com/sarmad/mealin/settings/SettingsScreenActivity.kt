package com.sarmad.mealin.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import java.util.Collections

// The instrumented test runs in the app process. This host lives in the debug
// app so ActivityScenario can open it there. It is not in the release app.
class SettingsScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                SettingsScreen(
                    state = SettingsScreenLaunch.state,
                    onIntent = { intent -> SettingsScreenLaunch.intents.add(intent) },
                )
            }
        }
    }
}

object SettingsScreenLaunch {
    lateinit var state: SettingsState
    val intents: MutableList<SettingsIntent> = Collections.synchronizedList(mutableListOf())
}
