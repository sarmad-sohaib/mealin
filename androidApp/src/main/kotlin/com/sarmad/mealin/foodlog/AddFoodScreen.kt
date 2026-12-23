package com.sarmad.mealin.foodlog

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Stored day: docs/decisions/2026-12-09-add-food-reads-the-stored-day.md
// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// Camera: docs/decisions/2026-12-11-add-opens-camera-and-describe.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Holder: docs/decisions/2026-12-19-platform-holders-keep-the-store.md
// The calorie line is logged.calories. This file does not calculate it.

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.sarmad.mealin.hold.StoreBinding
import com.sarmad.mealin.hold.heldEntryDecorators
import com.sarmad.mealin.hold.storeHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.sarmad.mealin.R
import com.sarmad.mealin.home.PopInnerStackOnTabReset
import com.sarmad.mealin.navigation.navMotion
import com.sarmad.mealin.navigation.pop
import com.sarmad.mealin.navigation.popToRoot
import kotlinx.serialization.Serializable
import com.sarmad.mealin.barcode.BarcodeScreen
import com.sarmad.mealin.camera.AddCameraScreen
import com.sarmad.mealin.customfood.CreateFoodScreen
import com.sarmad.mealin.customfood.CreateMealScreen
import com.sarmad.mealin.customfood.FoodShelves
import com.sarmad.mealin.db.InstalledDatabases
import kotlin.time.Clock

private enum class AddShelf(
    val label: Int,
    val tag: String,
) {
    All(
        label = R.string.food_tab_all,
        tag = "add-tab-all",
    ),
    MyFoods(
        label = R.string.food_tab_my_foods,
        tag = "add-tab-my-foods",
    ),
    MyMeals(
        label = R.string.food_tab_my_meals,
        tag = "add-tab-my-meals",
    ),
    Scanned(
        label = R.string.food_tab_scanned,
        tag = "add-tab-scanned",
    ),
    Described(
        label = R.string.food_tab_described,
        tag = "add-tab-described",
    ),
}

private enum class AddMeal(
    val label: Int,
    val tag: String,
    val type: String,
) {
    Breakfast(
        label = R.string.home_caption_breakfast,
        tag = "add-meal-breakfast",
        type = "breakfast",
    ),
    Lunch(
        label = R.string.home_caption_lunch,
        tag = "add-meal-lunch",
        type = "lunch",
    ),
    Dinner(
        label = R.string.home_caption_dinner,
        tag = "add-meal-dinner",
        type = "dinner",
    ),
    Snacks(
        label = R.string.home_caption_snacks,
        tag = "add-meal-snacks",
        type = "snack",
    ),
}

@Serializable
private sealed interface AddKey : NavKey {
    @Serializable
    data object Search : AddKey

    @Serializable
    data class Detail(
        val foodId: Long,
    ) : AddKey

    @Serializable
    data object CreateFood : AddKey

    @Serializable
    data object CreateMeal : AddKey

    @Serializable
    data object Barcode : AddKey

    @Serializable
    data object Camera : AddKey
}

@Composable
fun AddFoodScreen(
    databases: InstalledDatabases,
    clock: Clock,
    reduceMotion: Boolean,
    onLogged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val held = storeHolder(key = "add-food") {
        val store = addFoodStore(
            databases = databases,
            context = context,
            clock = clock,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val state by held.state.collectAsState()
    var shelves by remember { mutableStateOf(emptyShelves()) }
    var shelf by remember { mutableStateOf(AddShelf.All) }
    var meal by remember { mutableStateOf(AddMeal.Breakfast) }
    var query by remember { mutableStateOf("") }
    var openingFood by rememberSaveable { mutableStateOf(-1L) }
    var pickingRemote by rememberSaveable { mutableStateOf("") }
    val backStack = rememberNavBackStack(AddKey.Search)
    PopInnerStackOnTabReset { backStack.popToRoot() }
    LaunchedEffect(databases) {
        shelves = readFoodShelves(
            databases = databases,
            clock = clock,
        )
    }
    LaunchedEffect(state.logged?.foodLogId) {
        if (state.logged != null) {
            onLogged()
        }
    }
    LaunchedEffect(openingFood) {
        val foodId = openingFood
        if (foodId < 0L) {
            return@LaunchedEffect
        }
        held.applyJoin(FoodLogIntent.ShowFood(foodId = foodId))
        openingFood = -1L
        if (held.state.value.shown?.id == foodId) {
            backStack.add(AddKey.Detail(foodId = foodId))
        }
    }
    LaunchedEffect(pickingRemote) {
        val code = pickingRemote
        if (code.isEmpty()) {
            return@LaunchedEffect
        }
        held.applyJoin(FoodLogIntent.PickRemote(code = code))
        pickingRemote = ""
        val shown = held.state.value.shown
        if (shown != null) {
            backStack.add(AddKey.Detail(foodId = shown.id))
        }
    }
    val transition = navMotion(
        reduceMotion = reduceMotion,
        motion = MaterialTheme.motionScheme,
    )
    NavDisplay(
        backStack = backStack,
        entryDecorators = heldEntryDecorators(),
        modifier = modifier.fillMaxSize(),
        onBack = { backStack.pop() },
        transitionSpec = transition,
        popTransitionSpec = transition,
        entryProvider = entryProvider {
            entry<AddKey.Search> {
                SearchPage(
                    query = query,
                    onQuery = { query = it },
                    shelf = shelf,
                    onShelf = { shelf = it },
                    meal = meal,
                    onMeal = { meal = it },
                    shelves = shelves,
                    results = state.results,
                    remoteResults = state.remoteResults,
                    remoteFailure = state.remoteFailure,
                    onSearch = {
                        shelf = AddShelf.All
                        held.apply(
                            FoodLogIntent.Search(
                                query = query,
                                offset = 0,
                                limit = 10,
                            ),
                        )
                    },
                    onSearchOpenFoodFacts = {
                        shelf = AddShelf.All
                        held.apply(
                            FoodLogIntent.SearchOpenFoodFacts(query = query),
                        )
                    },
                    onOpen = { foodId ->
                        openingFood = foodId
                    },
                    onPickRemote = { code ->
                        pickingRemote = code
                    },
                    onCreateFood = { backStack.add(AddKey.CreateFood) },
                    onCreateMeal = { backStack.add(AddKey.CreateMeal) },
                    onScan = { backStack.add(AddKey.Barcode) },
                    onCamera = { backStack.add(AddKey.Camera) },
                    onDescribe = { backStack.add(AddKey.Camera) },
                )
            }
            entry<AddKey.Detail> {
                FoodDetail(
                    shown = state.shown,
                    meal = meal,
                    logged = state.logged,
                    onBack = { backStack.pop() },
                    onLog = {
                        val shown = state.shown ?: return@FoodDetail
                        held.apply(
                            FoodLogIntent.LogMeal(
                                mealType = meal.type,
                                foodId = shown.id,
                                servingId = shown.servingId,
                                quantity = 1f,
                            ),
                        )
                    },
                )
            }
            entry<AddKey.CreateFood> {
                CreateFoodScreen(
                    databases = databases,
                    clock = clock,
                    onBack = { backStack.pop() },
                    onSaved = {
                        backStack.pop()
                        shelf = AddShelf.MyFoods
                        shelves = readFoodShelves(
                            databases = databases,
                            clock = clock,
                        )
                    },
                )
            }
            entry<AddKey.CreateMeal> {
                CreateMealScreen(
                    databases = databases,
                    clock = clock,
                    mealType = meal.type,
                    mealLabel = meal.label,
                    onBack = { backStack.pop() },
                    onSaved = {
                        backStack.pop()
                        shelf = AddShelf.MyMeals
                        shelves = readFoodShelves(
                            databases = databases,
                            clock = clock,
                        )
                    },
                )
            }
            entry<AddKey.Barcode> {
                BarcodeScreen(
                    databases = databases,
                    clock = clock,
                    mealType = meal.type,
                    onBack = {
                        backStack.pop()
                        shelves = readFoodShelves(
                            databases = databases,
                            clock = clock,
                        )
                    },
                    onLogged = onLogged,
                )
            }
            entry<AddKey.Camera> {
                AddCameraScreen(
                    databases = databases,
                    clock = clock,
                    mealType = meal.type,
                    onBack = { backStack.pop() },
                    onLogged = onLogged,
                )
            }
        },
    )
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun SearchPage(
    query: String,
    onQuery: (String) -> Unit,
    shelf: AddShelf,
    onShelf: (AddShelf) -> Unit,
    meal: AddMeal,
    onMeal: (AddMeal) -> Unit,
    shelves: FoodShelves,
    results: List<FoodSearchHit>,
    remoteResults: List<RemoteFoodHit>,
    remoteFailure: NameSearchFailure?,
    onSearch: () -> Unit,
    onSearchOpenFoodFacts: () -> Unit,
    onOpen: (Long) -> Unit,
    onPickRemote: (String) -> Unit,
    onCreateFood: () -> Unit,
    onCreateMeal: () -> Unit,
    onScan: () -> Unit,
    onCamera: () -> Unit,
    onDescribe: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.home_place_add),
            modifier = Modifier.testTag("home-place-page-add"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AddMeal.entries.forEach { item ->
                FilterChip(
                    selected = meal == item,
                    onClick = { onMeal(item) },
                    label = { Text(text = stringResource(item.label)) },
                    modifier = Modifier.testTag(item.tag),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                modifier = Modifier
                    .weight(1f)
                    .testTag("add-query"),
                label = { Text(text = stringResource(R.string.food_query)) },
                singleLine = true,
            )
            Button(
                onClick = onSearch,
                modifier = Modifier.testTag("add-search"),
            ) {
                Text(text = stringResource(R.string.food_search))
            }
        }
        Button(
            onClick = onSearchOpenFoodFacts,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add-off-search"),
        ) {
            Text(text = stringResource(R.string.food_off_search))
        }
        if (remoteFailure != null) {
            Text(
                text = stringResource(remoteFailureLabel(remoteFailure)),
                modifier = Modifier.testTag("add-off-offline"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(
            onClick = onScan,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("barcode-open"),
        ) {
            Text(text = stringResource(R.string.barcode_open))
        }
        Button(
            onClick = onCamera,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("camera-open"),
        ) {
            Text(text = stringResource(R.string.camera_open))
        }
        Button(
            onClick = onDescribe,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("describe-open"),
        ) {
            Text(text = stringResource(R.string.describe_open))
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AddShelf.entries.forEach { item ->
                FilterChip(
                    selected = shelf == item,
                    onClick = { onShelf(item) },
                    label = { Text(text = stringResource(item.label)) },
                    modifier = Modifier.testTag(item.tag),
                )
            }
        }
        Text(
            text = stringResource(shelf.label),
            modifier = Modifier.testTag("add-shelf"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        when (shelf) {
            AddShelf.All -> {
                results.forEach { hit ->
                    FoodHit(
                        name = hit.name,
                        onOpen = { onOpen(hit.id) },
                    )
                }
                remoteResults.forEach { hit ->
                    FoodHit(
                        name = hit.name,
                        tag = "add-off-hit",
                        onOpen = { onPickRemote(hit.code) },
                    )
                }
            }
            AddShelf.MyFoods -> {
                CreateEntry(
                    label = R.string.create_food,
                    tag = "create-food-open",
                    onClick = onCreateFood,
                )
                ShelfNames(
                    names = shelves.myFoods,
                    tag = "my-food-name",
                )
            }
            AddShelf.MyMeals -> {
                CreateEntry(
                    label = R.string.create_meal,
                    tag = "create-meal-open",
                    onClick = onCreateMeal,
                )
                ShelfNames(
                    names = shelves.myMeals,
                    tag = "my-meal-name",
                )
            }
            AddShelf.Scanned -> ShelfNames(
                names = shelves.scanned,
                tag = "shelf-name",
            )
            AddShelf.Described -> ShelfNames(
                names = shelves.described,
                tag = "shelf-name",
            )
        }
    }
}

@Composable
private fun FoodHit(
    name: String,
    onOpen: () -> Unit,
    tag: String? = null,
) {
    Text(
        text = name,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun CreateEntry(
    label: Int,
    tag: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    ) {
        Text(text = stringResource(label))
    }
}

@Composable
private fun ShelfNames(
    names: List<String>,
    tag: String,
) {
    if (names.isEmpty()) {
        Text(
            text = stringResource(R.string.food_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    names.forEach { name ->
        Text(
            text = name,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .testTag(tag),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun FoodDetail(
    shown: ShownFood?,
    meal: AddMeal,
    logged: LoggedFood?,
    onBack: () -> Unit,
    onLog: () -> Unit,
) {
    val food = shown ?: return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.home_place_add),
            modifier = Modifier.testTag("home-place-page-add"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        TextButton(
            onClick = onBack,
            modifier = Modifier.testTag("add-back"),
        ) {
            Text(text = stringResource(R.string.home_back))
        }
        Text(
            text = stringResource(meal.label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = food.name,
            modifier = Modifier.testTag("add-food-name"),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Button(
            onClick = onLog,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add-log"),
        ) {
            Text(text = stringResource(R.string.food_log))
        }
        if (logged != null && logged.foodId == food.id) {
            Text(
                text = stringResource(R.string.food_kcal, logged.calories),
                modifier = Modifier.testTag("add-logged-calories"),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

private fun remoteFailureLabel(failure: NameSearchFailure): Int {
    return when (failure) {
        NameSearchFailure.NeedsConnection -> R.string.food_off_needs_connection
        NameSearchFailure.Unreadable -> R.string.food_off_unreadable
    }
}

private fun emptyShelves(): FoodShelves {
    return FoodShelves(
        myFoods = emptyList(),
        myMeals = emptyList(),
        scanned = emptyList(),
        described = emptyList(),
    )
}
