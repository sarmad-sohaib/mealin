package com.sarmad.mealin.navigation

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// Routes: docs/decisions/2026-12-15-official-navigation-owns-the-back-stack.md
// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// Settings: docs/decisions/2026-12-06-settings-screen-shows-the-water-unit-code.md
// Bookmarks: docs/decisions/2026-12-06-bookmark-screen-shows-the-opened-row.md
// Camera: docs/decisions/2026-12-07-camera-screen-collects-a-shared-store.md

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.sarmad.mealin.hold.StoreBinding
import com.sarmad.mealin.hold.heldEntryDecorators
import com.sarmad.mealin.hold.storeHolder
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable
import com.sarmad.mealin.bookmark.Bookmark
import com.sarmad.mealin.bookmark.BookmarkRepository
import com.sarmad.mealin.bookmark.BookmarkScreen
import com.sarmad.mealin.bookmark.BookmarkState
import com.sarmad.mealin.bookmark.BookmarkStore
import com.sarmad.mealin.recipes.forkueBaseUrl
import com.sarmad.mealin.budget.OnboardingGoal
import com.sarmad.mealin.camera.CameraScreen
import com.sarmad.mealin.camera.CameraStore
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.foodlog.FoodLogStore
import com.sarmad.mealin.foodlog.FoodScreen
import com.sarmad.mealin.foodlog.SqlDelightFoodSearch
import com.sarmad.mealin.foodlog.SqlDelightMealLogRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
import com.sarmad.mealin.start.StartRoute
import com.sarmad.mealin.water.SqlDelightWaterRepository
import com.sarmad.mealin.water.WaterContainer
import com.sarmad.mealin.water.WaterRepository
import com.sarmad.mealin.water.WaterScreen
import com.sarmad.mealin.water.WaterStore
import java.util.Locale
import kotlin.time.Clock

@Serializable
enum class MealRoute : NavKey {
    Water,
    Onboarding,
    Food,
    Recipes,
    Home,
    Settings,
    Bookmarks,
    Camera,
}

const val MealRouteExtra = "mealRoute"

@Composable
fun MealNavHost(
    databases: InstalledDatabases,
    clock: Clock,
    route: MealRoute? = null,
) {
    val opened = route ?: waterRouteFromIntent()
    if (opened == null) {
        StartRoute(
            databases = databases,
            clock = clock,
        )
        return
    }
    val backStack = rememberNavBackStack(opened)
    NavDisplay(
        backStack = backStack,
        entryDecorators = heldEntryDecorators(),
        onBack = { backStack.pop() },
        entryProvider = entryProvider {
            entry(MealRoute.Water) {
                val held = storeHolder(key = "fixture-water") {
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
                val state by held.state.collectAsState()
                WaterScreen(
                    state = state,
                    onIntent = held::apply,
                    onOpen = { name ->
                        val next = when (name) {
                            "onboarding" -> MealRoute.Onboarding
                            "food" -> MealRoute.Food
                            "bookmarks" -> MealRoute.Bookmarks
                            else -> null
                        }
                        if (next != null) {
                            backStack.add(next)
                        }
                    },
                )
            }
            entry(MealRoute.Onboarding) {
                OnboardingRoute(clock = clock)
            }
            entry(MealRoute.Food) {
                FoodRoute(
                    databases = databases,
                    clock = clock,
                )
            }
            entry(MealRoute.Recipes) {
                RecipesRoute()
            }
            entry(MealRoute.Home) {
                HomeRoute(clock = clock)
            }
            entry(MealRoute.Settings) {
                SettingsRoute()
            }
            entry(MealRoute.Bookmarks) {
                BookmarksRoute(clock = clock)
            }
            entry(MealRoute.Camera) {
                CameraRoute()
            }
        },
    )
}

@Composable
private fun waterRouteFromIntent(): MealRoute? {
    val activity = LocalContext.current as? Activity ?: return null
    return if (activity.intent?.getStringExtra(MealRouteExtra) == "water") {
        MealRoute.Water
    } else {
        null
    }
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
private fun OnboardingRoute(clock: Clock) {
    val held = storeHolder(key = "fixture-onboarding") {
        val store = OnboardingStore(
            repository = ClosedOnboardingRepository(),
            locale = AppLocale(
                languageTag = Locale.getDefault().toLanguageTag(),
            ),
            clock = clock,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val state by held.state.collectAsState()
    OnboardingScreen(
        state = state,
        onIntent = held::apply,
    )
}

@Composable
private fun FoodRoute(
    databases: InstalledDatabases,
    clock: Clock,
) {
    val held = storeHolder(key = "fixture-food") {
        val store = FoodLogStore(
            search = SqlDelightFoodSearch(databases.catalog),
            meals = SqlDelightMealLogRepository(
                catalog = databases.catalog,
                user = databases.user,
            ),
            clock = clock,
            io = Dispatchers.IO,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val state by held.state.collectAsState()
    FoodScreen(
        state = state,
        onIntent = held::apply,
    )
}

private const val oatDetailJson =
    """{"id":"42","name":"Oat bowl","url":"https://example.test/oat","minutes":{"total":15},"diet":["Vegetarian"],"ingredients":["Oats","Milk"],"nutrition":{"calories":320}}"""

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

private class MemoryBookmarkRepository : BookmarkRepository {
    private val rows = linkedMapOf<String, Bookmark>()

    override fun upsert(bookmark: Bookmark) {
        rows[bookmark.id] = bookmark
    }

    override fun bookmark(id: String): Bookmark? = rows[id]

    override fun bookmarks(): List<Bookmark> {
        return rows.values.filter { bookmark -> bookmark.isBookmarked }
    }

    override fun bookmarkedIds(): Set<String> {
        return rows.values.filter { bookmark -> bookmark.isBookmarked }.map { bookmark -> bookmark.id }.toSet()
    }

    override fun setBookmarked(
        id: String,
        isBookmarked: Boolean,
    ) {
        val row = rows[id] ?: return
        rows[id] = row.copy(isBookmarked = isBookmarked)
    }
}

@Composable
private fun RecipesRoute() {
    val held = storeHolder(key = "fixture-recipes") {
        val store = RecipeStore(
            baseUrl = forkueBaseUrl,
            http = mealHttpClient(androidHttpEngine()),
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val state by held.state.collectAsState()
    RecipeScreen(
        state = state,
        bookmarks = BookmarkState(
            opened = null,
            bookmarks = emptyList(),
            bookmarkedIds = emptySet(),
            error = null,
        ),
        reduceMotion = true,
        onIntent = held::apply,
        onBookmark = {},
    )
}

@Composable
private fun HomeRoute(clock: Clock) {
    val held = storeHolder(key = "fixture-home") {
        val store = HomeDayStore(
            meals = ClosedDayMeals(),
            water = ClosedWaterRepository(),
            budget = ClosedDayBudget(),
            burn = ZeroDayBurn,
            clock = clock,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val state by held.state.collectAsState()
    HomeScreen(
        state = state,
        onIntent = held::apply,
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
    val held = storeHolder(key = "fixture-settings") {
        val store = SettingsStore(
            repository = ClosedSettingsRepository(),
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val state by held.state.collectAsState()
    SettingsScreen(
        state = state,
        onIntent = held::apply,
    )
}

@Composable
private fun BookmarksRoute(clock: Clock) {
    val held = storeHolder(key = "fixture-bookmarks") {
        val store = BookmarkStore(
            bookmarks = MemoryBookmarkRepository(),
            recipes = RecipeStore(
                baseUrl = "https://example.test",
                http = mealHttpClient(localRecipeEngine()),
            ),
            clock = clock,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val state by held.state.collectAsState()
    BookmarkScreen(
        state = state,
        onIntent = held::apply,
    )
}

@Composable
private fun CameraRoute() {
    val held = storeHolder(key = "fixture-camera") {
        val store = CameraStore(
            recognizer = HttpFoodRecognizer(
                baseUrl = "https://example.test",
                http = mealHttpClient(androidHttpEngine()),
            ),
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val state by held.state.collectAsState()
    CameraScreen(
        state = state,
        onIntent = held::apply,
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
