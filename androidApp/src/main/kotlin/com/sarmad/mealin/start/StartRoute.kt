package com.sarmad.mealin.start

// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.onboarding.OnboardingStep
import com.sarmad.mealin.onboarding.OnboardingStore
import com.sarmad.mealin.onboarding.SqlDelightOnboardingRepository
import com.sarmad.mealin.seam.AppLocale
import java.util.Locale
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun StartRoute(databases: InstalledDatabases) {
    val store = remember(databases) {
        StartStore(
            repository = SqlDelightOnboardingRepository(database = databases.user),
            guest = SqlDelightGuestCalorieWriter(database = databases.user),
            locale = AppLocale(languageTag = Locale.getDefault().toLanguageTag()),
            clock = Clock.System,
            io = Dispatchers.IO,
        )
    }
    val profileStore = remember(databases) {
        OnboardingStore(
            repository = SqlDelightOnboardingRepository(database = databases.user),
            locale = AppLocale(languageTag = Locale.getDefault().toLanguageTag()),
            clock = Clock.System,
            opening = OnboardingStep.Body,
        )
    }
    val state by store.state.collectAsState()
    val profileState by profileStore.state.collectAsState()
    val scope = rememberCoroutineScope()
    StartScreen(
        state = state,
        profileState = profileState,
        reduceMotion = rememberReduceMotion(),
        onIntent = { intent ->
            scope.launch {
                store.apply(intent)
            }
        },
        onProfileIntent = { intent ->
            scope.launch {
                profileStore.apply(intent)
            }
        },
    )
}
