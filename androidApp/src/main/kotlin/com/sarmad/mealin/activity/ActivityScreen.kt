package com.sarmad.mealin.activity

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Activities: docs/decisions/2026-12-10-activities-show-the-stored-burn.md
// The numbers on screen are already on the store. This file does not multiply a MET.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.sarmad.mealin.hold.StoreBinding
import com.sarmad.mealin.hold.storeHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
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
import com.sarmad.mealin.activitylog.ActivityChoice
import com.sarmad.mealin.activitylog.ActivityIntent
import com.sarmad.mealin.activitylog.ActivityLevelChoice
import com.sarmad.mealin.activitylog.ActivityState
import com.sarmad.mealin.activitylog.ActivityStore
import com.sarmad.mealin.activitylog.SqlDelightActivityLogRepository
import com.sarmad.mealin.db.InstalledDatabases
import kotlin.time.Clock

private val DeepGreen = Color(0xFF01493E)
private val BrightGreen = Color(0xFF22C55E)

@Serializable
private enum class ActivityPage : NavKey {
    Today,
    List,
    Log,
}

@Composable
fun ActivityScreen(
    databases: InstalledDatabases,
    clock: Clock,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val held = storeHolder(key = "activity") {
        val store = ActivityStore(
            repository = SqlDelightActivityLogRepository(
                catalog = databases.catalog,
                user = databases.user,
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
    val backStack = rememberNavBackStack(ActivityPage.Today)
    PopInnerStackOnTabReset { backStack.popToRoot() }
    var openingId by rememberSaveable { mutableStateOf(-1L) }
    var loggingMinutes by rememberSaveable { mutableStateOf(-1) }
    var closing by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openingId) {
        val activityId = openingId
        if (activityId < 0L) {
            return@LaunchedEffect
        }
        held.applyJoin(ActivityIntent.OpenActivity(activityId = activityId))
        openingId = -1L
        if (held.state.value.selectedActivityId != 0L) {
            backStack.add(ActivityPage.Log)
        }
    }
    LaunchedEffect(loggingMinutes) {
        val minutes = loggingMinutes
        if (minutes < 0) {
            return@LaunchedEffect
        }
        held.applyJoin(ActivityIntent.Log(minutes = minutes))
        loggingMinutes = -1
        if (held.state.value.selectedActivityId == 0L) {
            backStack.popToRoot()
        }
    }
    LaunchedEffect(closing) {
        if (!closing) {
            return@LaunchedEffect
        }
        held.applyJoin(ActivityIntent.CloseActivity)
        closing = false
        backStack.pop()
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
        val transition = navMotion(
            reduceMotion = reduceMotion,
            motion = MaterialTheme.motionScheme,
        )
        NavDisplay(
            backStack = backStack,
            modifier = modifier.fillMaxSize(),
            onBack = { backStack.pop() },
            transitionSpec = transition,
            popTransitionSpec = transition,
            entryProvider = entryProvider {
                entry(ActivityPage.Today) {
                    TodayPage(
                        state = state,
                        onList = { backStack.add(ActivityPage.List) },
                    )
                }
                entry(ActivityPage.List) {
                    ListPage(
                        state = state,
                        onOpen = { activityId ->
                            openingId = activityId
                        },
                        onBack = { backStack.pop() },
                    )
                }
                entry(ActivityPage.Log) {
                    LogPage(
                        state = state,
                        onLevel = { levelId ->
                            held.apply(ActivityIntent.SelectLevel(levelId = levelId))
                        },
                        onLog = { minutes ->
                            loggingMinutes = minutes
                        },
                        onBack = {
                            closing = true
                        },
                    )
                }
            },
        )
    }
}

@Composable
private fun TodayPage(
    state: ActivityState,
    onList: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.home_place_activities),
            modifier = Modifier.testTag("home-place-page-activities"),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.activity_burned),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = state.burned.toString(),
            modifier = Modifier.testTag("activity-burn"),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        state.logged.forEach { line ->
            Text(
                text = line.name,
                modifier = Modifier.testTag("activity-logged-name"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = line.durationMinutes.toString(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = onList,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("activity-open-list"),
        ) {
            Text(text = stringResource(R.string.activity_list))
        }
    }
}

@Composable
private fun ListPage(
    state: ActivityState,
    onOpen: (Long) -> Unit,
    onBack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("activity-back"),
            ) {
                Text(text = stringResource(R.string.activity_back))
            }
        }
        item {
            Text(
                text = stringResource(R.string.activity_list),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        items(
            items = state.choices,
            key = { choice -> choice.id },
        ) { choice ->
            ChoiceButton(
                choice = choice,
                onOpen = onOpen,
            )
        }
    }
}

@Composable
private fun ChoiceButton(
    choice: ActivityChoice,
    onOpen: (Long) -> Unit,
) {
    OutlinedButton(
        onClick = { onOpen(choice.id) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity-choice-${choice.id}"),
    ) {
        Text(text = choice.name)
    }
}

@Composable
private fun LogPage(
    state: ActivityState,
    onLevel: (Long) -> Unit,
    onLog: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var typed by remember(state.selectedActivityId) { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("activity-back"),
        ) {
            Text(text = stringResource(R.string.activity_back))
        }
        Text(
            text = state.selectedName,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        state.levels.forEach { level ->
            LevelButton(
                level = level,
                onLevel = onLevel,
            )
        }
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("activity-duration"),
            label = { Text(text = stringResource(R.string.activity_minutes)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
        )
        Button(
            onClick = { onLog(typed.toIntOrNull() ?: 0) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("activity-log"),
        ) {
            Text(text = stringResource(R.string.activity_log))
        }
    }
}

@Composable
private fun LevelButton(
    level: ActivityLevelChoice,
    onLevel: (Long) -> Unit,
) {
    OutlinedButton(
        onClick = { onLevel(level.id) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity-level-${level.name}"),
    ) {
        Text(text = level.name)
    }
}
