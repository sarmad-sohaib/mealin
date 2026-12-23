package com.sarmad.mealin.start

// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sarmad.mealin.hold.StoreBinding
import com.sarmad.mealin.hold.storeHolder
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

@Composable
fun StartRoute(
    databases: InstalledDatabases,
    clock: Clock,
) {
    val started = storeHolder(key = "start") {
        val store = StartStore(
            repository = SqlDelightOnboardingRepository(database = databases.user),
            guest = SqlDelightGuestCalorieWriter(database = databases.user),
            locale = AppLocale(languageTag = Locale.getDefault().toLanguageTag()),
            clock = clock,
            io = Dispatchers.IO,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val profile = storeHolder(key = "start-profile") {
        val store = OnboardingStore(
            repository = SqlDelightOnboardingRepository(database = databases.user),
            locale = AppLocale(languageTag = Locale.getDefault().toLanguageTag()),
            clock = clock,
            opening = OnboardingStep.Body,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val home = storeHolder(key = "start-home") {
        val store = todayStore(
            databases = databases,
            clock = clock,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val meal = storeHolder(key = "start-meal") {
        val store = mealDetailStore(
            databases = databases,
            clock = clock,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val water = storeHolder(key = "start-water") {
        val store = WaterStore(
            repository = SqlDelightWaterRepository(
                database = databases.water,
                userDatabase = databases.user,
            ),
            clock = clock,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    var weight by remember(databases) { mutableStateOf(todayWeight(user = databases.user)) }
    val state by started.state.collectAsState()
    val profileState by profile.state.collectAsState()
    val homeState by home.state.collectAsState()
    val mealState by meal.state.collectAsState()
    val waterState by water.state.collectAsState()
    LaunchedEffect(state.step) {
        if (state.step == StartStep.Today) {
            weight = todayWeight(user = databases.user)
            home.apply(HomeDayIntent.ShowDay(date = home.state.value.date))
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
        onIntent = started::apply,
        onProfileIntent = profile::apply,
        onHomeIntent = home::apply,
        onMealIntent = meal::apply,
        onMealClosed = {
            home.apply(HomeDayIntent.ShowDay(date = home.state.value.date))
        },
        onWaterIntent = water::apply,
        onWaterClosed = {
            home.apply(HomeDayIntent.ShowDay(date = home.state.value.date))
        },
        activities = {
            ActivityScreen(
                databases = databases,
                clock = clock,
                reduceMotion = rememberReduceMotion(),
            )
        },
        recipes = {
            RecipesTab(
                databases = databases,
                clock = clock,
                reduceMotion = rememberReduceMotion(),
            )
        },
        add = {
            AddFoodScreen(
                databases = databases,
                clock = clock,
                reduceMotion = rememberReduceMotion(),
                onLogged = {
                    home.apply(HomeDayIntent.ShowDay(date = home.state.value.date))
                },
            )
        },
        progress = {
            ProgressScreen(
                databases = databases,
                clock = clock,
                reduceMotion = rememberReduceMotion(),
            )
        },
        databases = databases,
        clock = clock,
    )
}
