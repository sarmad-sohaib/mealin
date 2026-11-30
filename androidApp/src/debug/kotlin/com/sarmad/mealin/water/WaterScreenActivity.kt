package com.sarmad.mealin.water

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import java.util.Collections

// The instrumented test runs in the app process. This host lives in the debug
// app so ActivityScenario can open it there. It is not in the release app.
class WaterScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                WaterScreen(
                    state = WaterScreenLaunch.state,
                    onIntent = { intent -> WaterScreenLaunch.intents.add(intent) },
                )
            }
        }
    }
}

object WaterScreenLaunch {
    lateinit var state: WaterState
    val intents: MutableList<WaterIntent> = Collections.synchronizedList(mutableListOf())
}
