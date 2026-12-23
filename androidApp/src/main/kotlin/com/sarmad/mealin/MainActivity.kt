package com.sarmad.mealin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.db.openInstalledDatabases
import com.sarmad.mealin.navigation.MealNavHost

class MainActivity : ComponentActivity() {
    private val graph = AppGraph()
    private val databases: InstalledDatabases by lazy { openInstalledDatabases(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        graph.shared.clock.now()
        val installed = databases

        setContent {
            MealNavHost(
                databases = installed,
                clock = graph.shared.clock,
            )
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}