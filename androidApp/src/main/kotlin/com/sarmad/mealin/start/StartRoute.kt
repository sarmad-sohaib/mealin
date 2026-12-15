package com.sarmad.mealin.start

// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.sarmad.mealin.activity.ActivityScreen
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.foodlog.AddFoodScreen
import com.sarmad.mealin.progress.ProgressScreen
import com.sarmad.mealin.recipes.RecipesTab
import com.sarmad.mealin.home.HomeDayIntent
import com.sarmad.mealin.home.mealDetailStore
import com.sarmad.mealin.home.todayStore
import com.sarmad.mealin.home.todayWeight
import com.sarmad.mealin.water.SqlDelightWaterRepository
import com.sarmad.mealin.water.WaterStore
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
    val homeStore = remember(databases) { todayStore(databases) }
    val mealStore = remember(databases) { mealDetailStore(databases) }
    val waterStore = remember(databases) {
        WaterStore(
            repository = SqlDelightWaterRepository(
                database = databases.water,
                userDatabase = databases.user,
            ),
            clock = Clock.System,
        )
    }
    var weight by remember(databases) { mutableStateOf(todayWeight(user = databases.user)) }
    val state by store.state.collectAsState()
    val profileState by profileStore.state.collectAsState()
    val homeState by homeStore.state.collectAsState()
    val mealState by mealStore.state.collectAsState()
    val waterState by waterStore.state.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(state.step) {
        if (state.step == StartStep.Today) {
            weight = todayWeight(user = databases.user)
            homeStore.apply(HomeDayIntent.ShowDay(date = homeStore.state.value.date))
        }
    }
    StartScreen(
        state = state,
        profileState = profileState,
        homeState = homeState,
        mealState = mealState,
        waterState = waterState,
        weight = weight,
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
        onHomeIntent = { intent ->
            scope.launch {
                homeStore.apply(intent)
            }
        },
        onMealIntent = { intent ->
            scope.launch {
                mealStore.apply(intent)
            }
        },
        onMealClosed = {
            scope.launch {
                homeStore.apply(
                    HomeDayIntent.ShowDay(date = homeStore.state.value.date),
                )
            }
        },
        onWaterIntent = { intent ->
            scope.launch {
                waterStore.apply(intent)
            }
        },
        onWaterClosed = {
            scope.launch {
                homeStore.apply(
                    HomeDayIntent.ShowDay(date = homeStore.state.value.date),
                )
            }
        },
        activities = {
            ActivityScreen(
                databases = databases,
                reduceMotion = rememberReduceMotion(),
            )
        },
        recipes = {
            RecipesTab(
                databases = databases,
                reduceMotion = rememberReduceMotion(),
            )
        },
        add = {
            AddFoodScreen(
                databases = databases,
                reduceMotion = rememberReduceMotion(),
                onLogged = {
                    scope.launch {
                        homeStore.apply(
                            HomeDayIntent.ShowDay(date = homeStore.state.value.date),
                        )
                    }
                },
            )
        },
        progress = {
            ProgressScreen(
                databases = databases,
                reduceMotion = rememberReduceMotion(),
            )
        },
        databases = databases,
    )
}
