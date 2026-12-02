package com.sarmad.mealin.navigation

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// Routes: docs/decisions/2026-12-02-nav-host-shows-one-named-route.md

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.sarmad.mealin.onboarding.OnboardingRepository
import com.sarmad.mealin.onboarding.OnboardingScreen
import com.sarmad.mealin.onboarding.OnboardingStore
import com.sarmad.mealin.onboarding.SavedProfile
import com.sarmad.mealin.seam.AppLocale
import com.sarmad.mealin.water.WaterContainer
import com.sarmad.mealin.water.WaterRepository
import com.sarmad.mealin.water.WaterScreen
import com.sarmad.mealin.water.WaterStore
import java.util.Locale
import kotlin.time.Clock
import kotlinx.coroutines.launch

enum class MealRoute {
    Water,
    Onboarding,
}

@Composable
fun MealNavHost(
    route: MealRoute = MealRoute.Water,
) {
    if (route == MealRoute.Onboarding) {
        OnboardingRoute()
        return
    }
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

@Composable
private fun OnboardingRoute() {
    val onboardingStore = remember {
        OnboardingStore(
            repository = ClosedOnboardingRepository(),
            locale = AppLocale(
                languageTag = Locale.getDefault().toLanguageTag(),
            ),
        )
    }
    val state by onboardingStore.state.collectAsState()
    val scope = rememberCoroutineScope()
    OnboardingScreen(
        state = state,
        onIntent = { intent ->
            scope.launch {
                onboardingStore.apply(intent)
            }
        },
    )
}

private class ClosedOnboardingRepository : OnboardingRepository {
    override fun profile(): SavedProfile? = null

    override fun insertProfile(profile: SavedProfile?) = Unit
}
