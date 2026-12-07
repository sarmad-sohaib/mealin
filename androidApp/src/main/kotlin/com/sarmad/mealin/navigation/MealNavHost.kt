package com.sarmad.mealin.navigation

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// Routes: docs/decisions/2026-12-02-nav-host-shows-one-named-route.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// Settings: docs/decisions/2026-12-06-settings-screen-shows-the-water-unit-code.md
// Bookmarks: docs/decisions/2026-12-06-bookmark-screen-shows-the-opened-row.md
// Camera: docs/decisions/2026-12-07-camera-screen-collects-a-shared-store.md

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.sarmad.mealin.camera.CameraScreen
import com.sarmad.mealin.camera.CameraStore
import com.sarmad.mealin.foodlog.FoodLogStore
import com.sarmad.mealin.foodlog.FoodScreen
import com.sarmad.mealin.foodlog.FoodSearchHit
import com.sarmad.mealin.foodlog.FoodSearchRepository
import com.sarmad.mealin.foodlog.LoggedFood
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import com.sarmad.mealin.foodlog.MealLogRepository
import com.sarmad.mealin.home.DayBudget
import com.sarmad.mealin.home.DayMeals
import com.sarmad.mealin.home.HomeDayStore
import com.sarmad.mealin.home.HomeScreen
import com.sarmad.mealin.home.LoggedDay
import com.sarmad.mealin.home.ZeroDayBurn
import com.sarmad.mealin.onboarding.OnboardingIntent
import com.sarmad.mealin.onboarding.OnboardingRepository
import com.sarmad.mealin.onboarding.OnboardingScreen
import com.sarmad.mealin.onboarding.OnboardingStore
import com.sarmad.mealin.onboarding.SavedProfile
import com.sarmad.mealin.recipes.RecipeScreen
import com.sarmad.mealin.recipes.RecipeStore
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
    var current by remember { mutableStateOf(route) }
    if (current == MealRoute.Onboarding) {
        OnboardingRoute()
        return
    }
    if (current == MealRoute.Food) {
        FoodRoute()
        return
    }
    if (current == MealRoute.Recipes) {
        RecipesRoute()
        return
    }
    if (current == MealRoute.Home) {
        HomeRoute()
        return
    }
    if (current == MealRoute.Settings) {
        SettingsRoute()
        return
    }
    if (current == MealRoute.Bookmarks) {
        BookmarksRoute()
        return
    }
    if (current == MealRoute.Camera) {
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
        onOpen = { name ->
            current = when (name) {
                "onboarding" -> MealRoute.Onboarding
                "food" -> MealRoute.Food
                "bookmarks" -> MealRoute.Bookmarks
                else -> current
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
    val intents = remember { Channel<OnboardingIntent>(capacity = Channel.UNLIMITED) }
    LaunchedEffect(onboardingStore) {
        for (intent in intents) {
            onboardingStore.apply(intent)
        }
    }
    OnboardingScreen(
        state = state,
        onIntent = { intent ->
            intents.trySend(intent)
        },
    )
}

@Composable
private fun FoodRoute() {
    val foodStore = remember {
        FoodLogStore(
            search = FixtureFoodSearch(),
            meals = FixtureMealLog(),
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

private const val oatDetailJson =
    """{"status_code":true,"message":"listed","response":{"id":42,"title":"Oat bowl","category":"Breakfast","time":15,"procedures":["Boil","Stir"],"notes":["Serve warm"],"dietType":["Vegetarian"],"ingredients":["Oats","Milk"],"serving_size":"1 bowl","servings_per_recipe":"2","calories":320,"calories_from_fat":40,"total_fat":6,"saturated_fat":1,"cholesterol":5,"sodium":80,"total_carbohydrates":54,"dietary_fiber":8,"sugars":12,"protein":14,"vitamin_a":2,"vitamin_c":0,"calcium":110,"iron":3,"countries":["Pakistan"],"difficulty":1,"image_url":"https://example.test/oat.jpg"}}"""

private fun localRecipeEngine() = MockEngine {
    delay(400)
    respond(
        content = oatDetailJson,
        status = HttpStatusCode.OK,
        headers = headersOf(
            HttpHeaders.ContentType,
            ContentType.Application.Json.toString(),
        ),
    )
}

private class FixtureFoodSearch : FoodSearchRepository {
    override fun search(
        query: String,
        offset: Int,
        limit: Int,
    ): List<FoodSearchHit> {
        if (!query.contains("banana", ignoreCase = true)) {
            return emptyList()
        }
        return listOf(
            FoodSearchHit(
                id = 2L,
                name = "Banana",
            ),
        )
    }
}

private class FixtureMealLog : MealLogRepository {
    override fun logMeal(
        mealType: String,
        foodId: Long,
        servingId: Long,
        quantity: Float,
        atEpochMillis: Long,
        date: Int,
    ): LoggedFood {
        return LoggedFood(
            mealId = 1L,
            foodLogId = 1L,
            foodId = foodId,
            servingId = servingId,
            quantity = quantity,
            calories = 89f,
            protein = 1.09f,
            fat = 0.33f,
            carbohydrates = 22.84f,
        )
    }

    override fun loggedFood(foodLogId: Long): LoggedFood? = null
}

private class MemoryBookmarkRepository : BookmarkRepository {
    private val rows = linkedMapOf<Int, Bookmark>()

    override fun upsert(bookmark: Bookmark) {
        rows[bookmark.id] = bookmark
    }

    override fun bookmark(id: Int): Bookmark? = rows[id]

    override fun bookmarks(): List<Bookmark> {
        return rows.values.filter { bookmark -> bookmark.isBookmarked }
    }

    override fun bookmarkedIds(): Set<Int> {
        return rows.values.filter { bookmark -> bookmark.isBookmarked }.map { bookmark -> bookmark.id }.toSet()
    }

    override fun setBookmarked(
        id: Int,
        isBookmarked: Boolean,
    ) {
        val row = rows[id] ?: return
        rows[id] = row.copy(isBookmarked = isBookmarked)
    }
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
            bookmarks = MemoryBookmarkRepository(),
            recipes = RecipeStore(
                baseUrl = "https://example.test",
                http = mealHttpClient(localRecipeEngine()),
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
    val cameraStore = remember {
        CameraStore(
            recognizer = HttpFoodRecognizer(
                baseUrl = "https://example.test",
                http = mealHttpClient(androidHttpEngine()),
            ),
        )
    }
    val state by cameraStore.state.collectAsState()
    val scope = rememberCoroutineScope()
    CameraScreen(
        state = state,
        onIntent = { intent ->
            scope.launch {
                cameraStore.apply(intent)
            }
        },
    )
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
