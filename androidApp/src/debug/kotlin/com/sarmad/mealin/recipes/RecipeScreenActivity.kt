package com.sarmad.mealin.recipes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import java.util.Collections

// The instrumented test runs in the app process. This host lives in the debug
// app so ActivityScenario can open it there. It is not in the release app.
class RecipeScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val state by RecipeScreenLaunch.state
                RecipeScreen(
                    state = state,
                    onIntent = { intent -> RecipeScreenLaunch.intents.add(intent) },
                )
            }
        }
    }
}

object RecipeScreenLaunch {
    val state = mutableStateOf(RecipeState())
    val intents: MutableList<RecipeIntent> = Collections.synchronizedList(mutableListOf())
}
