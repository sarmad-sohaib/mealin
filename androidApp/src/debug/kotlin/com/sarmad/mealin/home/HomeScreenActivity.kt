package com.sarmad.mealin.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import java.util.Collections

// The instrumented test runs in the app process. This host lives in the debug
// app so ActivityScenario can open it there. It is not in the release app.
class HomeScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                HomeScreen(
                    state = HomeScreenLaunch.state,
                    onIntent = { intent -> HomeScreenLaunch.intents.add(intent) },
                    onMealShortcut = { mealType -> HomeScreenLaunch.mealTypes.add(mealType) },
                )
            }
        }
    }
}

object HomeScreenLaunch {
    lateinit var state: HomeDayState
    val intents: MutableList<HomeDayIntent> = Collections.synchronizedList(mutableListOf())
    val mealTypes: MutableList<String> = Collections.synchronizedList(mutableListOf())
}
