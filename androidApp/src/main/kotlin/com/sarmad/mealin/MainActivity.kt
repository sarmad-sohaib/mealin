package com.sarmad.mealin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sarmad.mealin.navigation.MealNavHost

class MainActivity : ComponentActivity() {
    private val graph = AppGraph()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        graph.shared.clock.now()

        setContent {
            MealNavHost()
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}