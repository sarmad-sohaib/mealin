package com.sarmad.mealin.foodlog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import java.util.Collections

// The instrumented test runs in the app process. This host lives in the debug
// app so ActivityScenario can open it there. It is not in the release app.
class FoodScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                FoodScreen(
                    state = FoodScreenLaunch.state,
                    onIntent = { intent -> FoodScreenLaunch.intents.add(intent) },
                )
            }
        }
    }
}

object FoodScreenLaunch {
    lateinit var state: FoodLogState
    val intents: MutableList<FoodLogIntent> = Collections.synchronizedList(mutableListOf())
}
