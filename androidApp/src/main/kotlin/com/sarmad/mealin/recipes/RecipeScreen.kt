package com.sarmad.mealin.recipes

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Forkue: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
// The lines are already on the store. This file does not call Forkue and does not keep cooking steps.

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R
import com.sarmad.mealin.bookmark.Bookmark
import com.sarmad.mealin.bookmark.BookmarkIntent
import com.sarmad.mealin.bookmark.BookmarkState
import com.sarmad.mealin.bookmark.BookmarkStore
import com.sarmad.mealin.bookmark.SqlDelightBookmarkRepository
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.seam.androidHttpEngine
import com.sarmad.mealin.seam.mealHttpClient
import kotlin.time.Clock
import kotlinx.coroutines.launch

const val recipesLocalExtra = "mealin.recipes.local"

private const val recipePreviewCount = 8

private val DeepGreen = Color(0xFF01493E)
private val BrightGreen = Color(0xFF22C55E)

private enum class RecipePage {
    List,
    All,
    Detail,
}

@Composable
fun RecipesTab(
    databases: InstalledDatabases,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val local = remember { context.recipesLocal() }
    val recipeStore = remember(databases, local) {
        RecipeStore(
            baseUrl = if (local) localForkueBaseUrl else forkueBaseUrl,
            http = if (local) {
                localForkueClient()
            } else {
                mealHttpClient(androidHttpEngine())
            },
        )
    }
    val bookmarkStore = remember(databases, recipeStore) {
        BookmarkStore(
            bookmarks = SqlDelightBookmarkRepository(user = databases.user),
            recipes = recipeStore,
            clock = Clock.System,
        )
    }
    val state by recipeStore.state.collectAsState()
    val bookmarks by bookmarkStore.state.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(recipeStore) {
        recipeStore.apply(RecipeIntent.LoadList)
    }
    MaterialExpressiveTheme(
        colorScheme = lightColorScheme(
            primary = DeepGreen,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD7F5E8),
            onPrimaryContainer = DeepGreen,
            secondary = BrightGreen,
            onSecondary = Color(0xFF052E16),
            background = Color(0xFFF4FBF7),
            surface = Color(0xFFF4FBF7),
            onSurface = Color(0xFF10211E),
            onSurfaceVariant = Color(0xFF3E534C),
        ),
    ) {
        RecipeScreen(
            state = state,
            bookmarks = bookmarks,
            reduceMotion = reduceMotion,
            onIntent = { intent ->
                scope.launch {
                    recipeStore.apply(intent)
                }
            },
            onBookmark = { intent ->
                scope.launch {
                    bookmarkStore.apply(intent)
                }
            },
            modifier = modifier,
        )
    }
}

@Composable
fun RecipeScreen(
    state: RecipeState,
    bookmarks: BookmarkState,
    reduceMotion: Boolean,
    onIntent: (RecipeIntent) -> Unit,
    onBookmark: (BookmarkIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var page by remember { mutableStateOf(RecipePage.List) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = page,
        modifier = modifier.fillMaxSize(),
        transitionSpec = { pageTransition(reduceMotion = reduceMotion, motion = motion) },
        label = "recipe-page",
    ) { current ->
        when (current) {
            RecipePage.List -> ListPage(
                state = state,
                bookmarks = bookmarks,
                onSeeAll = { page = RecipePage.All },
                onOpen = { id ->
                    selectedId = id
                    page = RecipePage.Detail
                    onIntent(RecipeIntent.LoadCard(id = id))
                },
            )
            RecipePage.All -> AllPage(
                state = state,
                onBack = { page = RecipePage.List },
                onOpen = { id ->
                    selectedId = id
                    page = RecipePage.Detail
                    onIntent(RecipeIntent.LoadCard(id = id))
                },
            )
            RecipePage.Detail -> DetailPage(
                state = state,
                bookmarks = bookmarks,
                selectedId = selectedId,
                onBack = { page = RecipePage.List },
                onBookmark = onBookmark,
            )
        }
    }
}

@Composable
private fun ListPage(
    state: RecipeState,
    bookmarks: BookmarkState,
    onSeeAll: () -> Unit,
    onOpen: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.home_place_recipes),
            modifier = Modifier.testTag("home-place-page-recipes"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        SavedTitles(bookmarks = bookmarks.bookmarks)
        state.recipes.take(recipePreviewCount).forEach { recipe ->
            RecipeRow(
                recipe = recipe,
                titleTag = "recipe-row-${recipe.id}",
                onOpen = onOpen,
            )
        }
        Button(
            onClick = onSeeAll,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("recipe-see-all"),
        ) {
            Text(text = stringResource(R.string.recipes_see_all))
        }
    }
}

@Composable
private fun AllPage(
    state: RecipeState,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("recipe-back"),
        ) {
            Text(text = stringResource(R.string.recipes_back))
        }
        Text(
            text = stringResource(R.string.recipes_see_all),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        state.recipes.forEach { recipe ->
            Text(
                text = recipe.title,
                modifier = Modifier.testTag("recipe-all-${recipe.id}"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            RecipeOpenButton(
                recipe = recipe,
                onOpen = onOpen,
            )
        }
    }
}

@Composable
private fun DetailPage(
    state: RecipeState,
    bookmarks: BookmarkState,
    selectedId: String?,
    onBack: () -> Unit,
    onBookmark: (BookmarkIntent) -> Unit,
) {
    val card = state.card?.takeIf { recipe -> recipe.id == selectedId }
    val saved = bookmarks.opened?.takeIf { bookmark -> bookmark.id == selectedId }
    val listed = state.recipes.firstOrNull { recipe -> recipe.id == selectedId }
    val title = saved?.title ?: card?.title ?: listed?.title.orEmpty()
    val savedCalories = saved?.calories
    val stub = saved != null && savedCalories == null
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("recipe-back"),
        ) {
            Text(text = stringResource(R.string.recipes_back))
        }
        Text(
            text = title,
            modifier = Modifier.testTag("recipe-detail-title"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val savedTitle = saved?.title
        if (savedTitle != null) {
            Text(
                text = savedTitle,
                modifier = Modifier.testTag("recipe-saved-title"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (!stub && saved != null && savedCalories != null) {
            CardLines(
                calories = savedCalories,
                caloriesTag = "recipe-saved-calories",
                ingredients = saved.ingredients,
                diet = saved.dietType,
            )
        } else if (!stub && card != null) {
            CardLines(
                calories = card.calories,
                caloriesTag = "recipe-calories",
                ingredients = card.ingredients,
                diet = card.diet,
            )
        }
        if (card != null) {
            Text(
                text = stringResource(R.string.recipes_credit),
                modifier = Modifier.testTag("recipe-credit"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val uriHandler = LocalUriHandler.current
            Text(
                text = card.url,
                modifier = Modifier
                    .testTag("recipe-url")
                    .clickable { uriHandler.openUri(card.url) },
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Button(
            onClick = {
                val id = selectedId ?: return@Button
                onBookmark(
                    BookmarkIntent.Bookmark(
                        id = id,
                        title = listed?.title ?: card?.title,
                    ),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("recipe-bookmark"),
        ) {
            Text(text = stringResource(R.string.recipes_bookmark))
        }
    }
}

@Composable
private fun CardLines(
    calories: Int,
    caloriesTag: String,
    ingredients: List<String>,
    diet: List<String>,
) {
    Text(
        text = calories.toString(),
        modifier = Modifier.testTag(caloriesTag),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    ingredients.forEach { ingredient ->
        Text(
            text = ingredient,
            modifier = Modifier.testTag("recipe-ingredient"),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
    diet.forEach { label ->
        Text(
            text = label,
            modifier = Modifier.testTag("recipe-diet"),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SavedTitles(bookmarks: List<Bookmark>) {
    bookmarks.forEach { saved ->
        val title = saved.title ?: return@forEach
        Text(
            text = title,
            modifier = Modifier.testTag("recipe-saved-title"),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun RecipeRow(
    recipe: RecipeSummary,
    titleTag: String,
    onOpen: (String) -> Unit,
) {
    Text(
        text = recipe.title,
        modifier = Modifier.testTag(titleTag),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = recipe.minutes.toString(),
        modifier = Modifier.testTag("recipe-minutes-${recipe.id}"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val image = recipe.imageUrl
    if (image != null) {
        Text(
            text = image,
            modifier = Modifier.testTag("recipe-image-${recipe.id}"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    RecipeOpenButton(
        recipe = recipe,
        onOpen = onOpen,
    )
}

@Composable
private fun RecipeOpenButton(
    recipe: RecipeSummary,
    onOpen: (String) -> Unit,
) {
    OutlinedButton(
        onClick = { onOpen(recipe.id) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recipe-open-${recipe.id}"),
    ) {
        Text(text = stringResource(R.string.recipes_open))
    }
}

private fun pageTransition(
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

private fun Context.recipesLocal(): Boolean {
    return findActivity()?.intent?.getBooleanExtra(recipesLocalExtra, false) == true
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) {
            return current
        }
        current = current.baseContext
    }
    return null
}
