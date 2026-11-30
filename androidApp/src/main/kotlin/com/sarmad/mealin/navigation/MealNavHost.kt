package com.sarmad.mealin.navigation

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Composition root: docs/decisions/2026-11-27-constructor-injection.md

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.sarmad.mealin.water.WaterContainer
import com.sarmad.mealin.water.WaterRepository
import com.sarmad.mealin.water.WaterScreen
import com.sarmad.mealin.water.WaterStore
import kotlin.time.Clock
import kotlinx.coroutines.launch

@Composable
fun MealNavHost() {
    val waterStore = remember {
        WaterStore(
            repository = ClosedWaterRepository(),
            clock = Clock.System,
        )
    }
    val state by waterStore.state.collectAsState()
    val scope = rememberCoroutineScope()
    WaterScreen(
        state = state,
        onIntent = { intent ->
            scope.launch {
                waterStore.apply(intent)
            }
        },
    )
}

private class ClosedWaterRepository : WaterRepository {
    override fun containers(): List<WaterContainer> = emptyList()

    override fun consumedMillilitres(date: Int): Int = 0

    override fun logWater(
        containerId: Long,
        date: Int,
        atEpochMillis: Long,
    ) = Unit

    override fun goalMillilitres(): Int = 0
}
