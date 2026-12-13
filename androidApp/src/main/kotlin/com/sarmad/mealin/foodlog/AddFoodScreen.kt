package com.sarmad.mealin.foodlog

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Stored day: docs/decisions/2026-12-09-add-food-reads-the-stored-day.md
// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// Camera: docs/decisions/2026-12-11-add-opens-camera-and-describe.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The calorie line is logged.calories. This file does not calculate it.

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R
import com.sarmad.mealin.barcode.BarcodeScreen
import com.sarmad.mealin.camera.AddCameraScreen
import com.sarmad.mealin.customfood.CreateFoodScreen
import com.sarmad.mealin.customfood.CreateMealScreen
import com.sarmad.mealin.customfood.FoodShelves
import com.sarmad.mealin.db.InstalledDatabases
import kotlinx.coroutines.launch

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

private enum class AddPage {
    Search,
    CreateFood,
    CreateMeal,
    Barcode,
    Camera,
}

private enum class AddFrame {
    Search,
    Detail,
    CreateFood,
    CreateMeal,
    Barcode,
    Camera,
}

@Composable
fun AddFoodScreen(
    databases: InstalledDatabases,
    reduceMotion: Boolean,
    onLogged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val store = remember(databases) { addFoodStore(databases) }
    val state by store.state.collectAsState()
    val scope = rememberCoroutineScope()
    var shelves by remember { mutableStateOf(emptyShelves()) }
    var shelf by remember { mutableStateOf(AddShelf.All) }
    var meal by remember { mutableStateOf(AddMeal.Breakfast) }
    var query by remember { mutableStateOf("") }
    var opened by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(AddPage.Search) }
    LaunchedEffect(databases) {
        shelves = readFoodShelves(databases)
    }
    LaunchedEffect(state.logged?.foodLogId) {
        if (state.logged != null) {
            onLogged()
        }
    }
    val motion = MaterialTheme.motionScheme
    val frame = when (page) {
        AddPage.CreateFood -> AddFrame.CreateFood
        AddPage.CreateMeal -> AddFrame.CreateMeal
        AddPage.Barcode -> AddFrame.Barcode
        AddPage.Camera -> AddFrame.Camera
        AddPage.Search -> if (opened && state.shown != null) AddFrame.Detail else AddFrame.Search
    }
    AnimatedContent(
        targetState = frame,
        modifier = modifier.fillMaxSize(),
        transitionSpec = { addTransition(reduceMotion = reduceMotion, motion = motion) },
        label = "add-food",
    ) { current ->
        when (current) {
            AddFrame.Detail -> FoodDetail(
                shown = state.shown,
                meal = meal,
                logged = state.logged,
                onBack = { opened = false },
                onLog = {
                    val shown = state.shown ?: return@FoodDetail
                    scope.launch {
                        store.apply(
                            FoodLogIntent.LogMeal(
                                mealType = meal.type,
                                foodId = shown.id,
                                servingId = shown.servingId,
                                quantity = 1f,
                            ),
                        )
                    }
                },
            )
            AddFrame.CreateFood -> CreateFoodScreen(
                databases = databases,
                onBack = { page = AddPage.Search },
                onSaved = {
                    page = AddPage.Search
                    shelf = AddShelf.MyFoods
                    shelves = readFoodShelves(databases)
                },
            )
            AddFrame.CreateMeal -> CreateMealScreen(
                databases = databases,
                mealType = meal.type,
                mealLabel = meal.label,
                onBack = { page = AddPage.Search },
                onSaved = {
                    page = AddPage.Search
                    shelf = AddShelf.MyMeals
                    shelves = readFoodShelves(databases)
                },
            )
            AddFrame.Barcode -> BarcodeScreen(
                databases = databases,
                mealType = meal.type,
                onBack = {
                    page = AddPage.Search
                    shelves = readFoodShelves(databases)
                },
                onLogged = onLogged,
            )
            AddFrame.Camera -> AddCameraScreen(
                databases = databases,
                mealType = meal.type,
                onBack = { page = AddPage.Search },
                onLogged = onLogged,
            )
            AddFrame.Search -> SearchPage(
                query = query,
                onQuery = { query = it },
                shelf = shelf,
                onShelf = { shelf = it },
                meal = meal,
                onMeal = { meal = it },
                shelves = shelves,
                results = state.results,
                onSearch = {
                    shelf = AddShelf.All
                    scope.launch {
                        store.apply(
                            FoodLogIntent.Search(
                                query = query,
                                offset = 0,
                                limit = 10,
                            ),
                        )
                    }
                },
                onOpen = { foodId ->
                    scope.launch {
                        store.apply(FoodLogIntent.ShowFood(foodId = foodId))
                        if (store.state.value.shown?.id == foodId) {
                            opened = true
                        }
                    }
                },
                onCreateFood = { page = AddPage.CreateFood },
                onCreateMeal = { page = AddPage.CreateMeal },
                onScan = { page = AddPage.Barcode },
                onCamera = { page = AddPage.Camera },
                onDescribe = { page = AddPage.Camera },
            )
        }
    }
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
    onSearch: () -> Unit,
    onOpen: (Long) -> Unit,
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
            AddShelf.All -> results.forEach { hit ->
                FoodHit(
                    name = hit.name,
                    onOpen = { onOpen(hit.id) },
                )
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
) {
    Text(
        text = name,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 18.dp),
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

private fun emptyShelves(): FoodShelves {
    return FoodShelves(
        myFoods = emptyList(),
        myMeals = emptyList(),
        scanned = emptyList(),
        described = emptyList(),
    )
}

private fun addTransition(
    reduceMotion: Boolean,
    motion: MotionScheme,
): ContentTransform {
    if (reduceMotion) {
        return fadeIn(animationSpec = motion.fastEffectsSpec()) togetherWith
            fadeOut(animationSpec = motion.fastEffectsSpec())
    }
    val enter = slideInHorizontally(
        animationSpec = motion.defaultSpatialSpec<IntOffset>(),
    ) { width -> width / 5 } + fadeIn(animationSpec = motion.defaultEffectsSpec())
    val exit = slideOutHorizontally(
        animationSpec = motion.defaultSpatialSpec<IntOffset>(),
    ) { width -> -width / 5 } + fadeOut(animationSpec = motion.defaultEffectsSpec())
    return enter togetherWith exit
}
