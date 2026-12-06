package com.sarmad.mealin.navigation

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// Routes: docs/decisions/2026-12-02-nav-host-shows-one-named-route.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// Settings: docs/decisions/2026-12-06-settings-screen-shows-the-water-unit-code.md
// Bookmarks: docs/decisions/2026-12-06-bookmark-screen-shows-the-opened-row.md
// Camera: docs/decisions/2026-12-06-camera-screen-shows-the-recognizer-name.md

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.sarmad.mealin.bookmark.Bookmark
import com.sarmad.mealin.bookmark.BookmarkRepository
import com.sarmad.mealin.bookmark.BookmarkScreen
import com.sarmad.mealin.bookmark.BookmarkStore
import com.sarmad.mealin.budget.OnboardingGoal
import com.sarmad.mealin.camera.CameraIntent
import com.sarmad.mealin.camera.CameraScreen
import com.sarmad.mealin.camera.CameraState
import com.sarmad.mealin.foodlog.FoodLogStore
import com.sarmad.mealin.foodlog.FoodScreen
import com.sarmad.mealin.foodlog.FoodSearchHit
import com.sarmad.mealin.foodlog.FoodSearchRepository
import com.sarmad.mealin.foodlog.LoggedFood
import com.sarmad.mealin.foodlog.MealLogRepository
import com.sarmad.mealin.home.DayBudget
import com.sarmad.mealin.home.DayMeals
import com.sarmad.mealin.home.HomeDayStore
import com.sarmad.mealin.home.HomeScreen
import com.sarmad.mealin.home.LoggedDay
import com.sarmad.mealin.home.ZeroDayBurn
import com.sarmad.mealin.onboarding.OnboardingRepository
import com.sarmad.mealin.onboarding.OnboardingScreen
import com.sarmad.mealin.onboarding.OnboardingStore
import com.sarmad.mealin.onboarding.SavedProfile
import com.sarmad.mealin.recipes.RecipeScreen
import com.sarmad.mealin.recipes.RecipeStore
import com.sarmad.mealin.recognizer.FoodRecognizer
import com.sarmad.mealin.recognizer.HttpFoodRecognizer
import com.sarmad.mealin.seam.AppLocale
import com.sarmad.mealin.seam.androidHttpEngine
import com.sarmad.mealin.seam.mealHttpClient
import com.sarmad.mealin.settings.SettingsProfile
import com.sarmad.mealin.settings.SettingsRepository
import com.sarmad.mealin.settings.SettingsScreen
import com.sarmad.mealin.settings.SettingsStore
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
    Food,
    Recipes,
    Home,
    Settings,
    Bookmarks,
    Camera,
}

@Composable
fun MealNavHost(
    route: MealRoute = MealRoute.Water,
) {
    if (route == MealRoute.Onboarding) {
        OnboardingRoute()
        return
    }
    if (route == MealRoute.Food) {
        FoodRoute()
        return
    }
    if (route == MealRoute.Recipes) {
        RecipesRoute()
        return
    }
    if (route == MealRoute.Home) {
        HomeRoute()
        return
    }
    if (route == MealRoute.Settings) {
        SettingsRoute()
        return
    }
    if (route == MealRoute.Bookmarks) {
        BookmarksRoute()
        return
    }
    if (route == MealRoute.Camera) {
        CameraRoute()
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

@Composable
private fun FoodRoute() {
    val foodStore = remember {
        FoodLogStore(
            search = ClosedFoodSearch(),
            meals = ClosedMealLog(),
            clock = Clock.System,
        )
    }
    val state by foodStore.state.collectAsState()
    val scope = rememberCoroutineScope()
    FoodScreen(
        state = state,
        onIntent = { intent ->
            scope.launch {
                foodStore.apply(intent)
            }
        },
    )
}

private class ClosedFoodSearch : FoodSearchRepository {
    override fun search(
        query: String,
        offset: Int,
        limit: Int,
    ): List<FoodSearchHit> = emptyList()
}

private class ClosedMealLog : MealLogRepository {
    override fun logMeal(
        mealType: String,
        foodId: Long,
        servingId: Long,
        quantity: Float,
        atEpochMillis: Long,
        date: Int,
    ): LoggedFood = LoggedFood(
        mealId = 0L,
        foodLogId = 0L,
        foodId = foodId,
        servingId = servingId,
        quantity = quantity,
        calories = 0f,
        protein = 0f,
        fat = 0f,
        carbohydrates = 0f,
    )

    override fun loggedFood(foodLogId: Long): LoggedFood? = null
}

@Composable
private fun RecipesRoute() {
    val recipeStore = remember {
        RecipeStore(
            baseUrl = "https://example.test",
            http = mealHttpClient(androidHttpEngine()),
        )
    }
    val state by recipeStore.state.collectAsState()
    val scope = rememberCoroutineScope()
    RecipeScreen(
        state = state,
        onIntent = { intent ->
            scope.launch {
                recipeStore.apply(intent)
            }
        },
    )
}

@Composable
private fun HomeRoute() {
    val homeStore = remember {
        HomeDayStore(
            meals = ClosedDayMeals(),
            water = ClosedWaterRepository(),
            budget = ClosedDayBudget(),
            burn = ZeroDayBurn,
            clock = Clock.System,
        )
    }
    val state by homeStore.state.collectAsState()
    val scope = rememberCoroutineScope()
    HomeScreen(
        state = state,
        onIntent = { intent ->
            scope.launch {
                homeStore.apply(intent)
            }
        },
        onMealShortcut = {},
    )
}

private class ClosedDayMeals : DayMeals {
    override fun forDate(date: Int): LoggedDay {
        return LoggedDay(
            eaten = 0,
            breakfast = 0,
            lunch = 0,
            dinner = 0,
            snacks = 0,
        )
    }
}

private class ClosedDayBudget : DayBudget {
    override fun calorieBudget(date: Int): Int = 0

    override fun weightGoal(): OnboardingGoal? = null
}

@Composable
private fun SettingsRoute() {
    val settingsStore = remember {
        SettingsStore(
            repository = ClosedSettingsRepository(),
        )
    }
    val state by settingsStore.state.collectAsState()
    val scope = rememberCoroutineScope()
    SettingsScreen(
        state = state,
        onIntent = { intent ->
            scope.launch {
                settingsStore.apply(intent)
            }
        },
    )
}

@Composable
private fun BookmarksRoute() {
    val bookmarkStore = remember {
        BookmarkStore(
            bookmarks = ClosedBookmarkRepository(),
            recipes = RecipeStore(
                baseUrl = "https://example.test",
                http = mealHttpClient(androidHttpEngine()),
            ),
            clock = Clock.System,
        )
    }
    val state by bookmarkStore.state.collectAsState()
    val scope = rememberCoroutineScope()
    BookmarkScreen(
        state = state,
        onIntent = { intent ->
            scope.launch {
                bookmarkStore.apply(intent)
            }
        },
    )
}

@Composable
private fun CameraRoute() {
    val recognizer: FoodRecognizer = remember {
        HttpFoodRecognizer(
            baseUrl = "https://example.test",
            http = mealHttpClient(androidHttpEngine()),
        )
    }
    var state by remember { mutableStateOf(CameraState()) }
    val scope = rememberCoroutineScope()
    CameraScreen(
        state = state,
        onIntent = { intent ->
            scope.launch {
                val result = when (intent) {
                    is CameraIntent.Describe -> recognizer.describe(prompt = intent.prompt)
                    is CameraIntent.Scan -> recognizer.scan(photo = intent.photo)
                }
                state = CameraState(
                    prompt = state.prompt,
                    photo = state.photo,
                    result = result,
                )
            }
        },
    )
}

private class ClosedBookmarkRepository : BookmarkRepository {
    override fun upsert(bookmark: Bookmark) = Unit

    override fun bookmark(id: Int): Bookmark? = null

    override fun bookmarks(): List<Bookmark> = emptyList()

    override fun bookmarkedIds(): Set<Int> = emptySet()

    override fun setBookmarked(
        id: Int,
        isBookmarked: Boolean,
    ) = Unit
}

private class ClosedSettingsRepository : SettingsRepository {
    override fun profile(): SettingsProfile? = null

    override fun setWeightUnit(unit: String) = Unit

    override fun setWaterUnit(unit: String) = Unit

    override fun setHeightUnit(unit: String) = Unit

    override fun setLanguageCode(languageCode: String) = Unit

    override fun updateGender(gender: String) = Unit

    override fun updateHeight(heightCm: Int) = Unit

    override fun updateAge(ageYears: Int) = Unit

    override fun replaceProfile(
        heightCm: Int,
        ageYears: Int,
        gender: String,
    ) = Unit
}

private class ClosedOnboardingRepository : OnboardingRepository {
    override fun profile(): SavedProfile? = null

    override fun insertProfile(profile: SavedProfile?) = Unit
}
