package com.sarmad.mealin.progress

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Progress: docs/decisions/2026-12-10-progress-returns-from-the-goal-steps.md
// The numbers on screen are already on the stores. This file does not convert them.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.onboarding.GoalScreen
import com.sarmad.mealin.onboarding.OnboardingIntent
import com.sarmad.mealin.onboarding.OnboardingState
import com.sarmad.mealin.onboarding.OnboardingStore
import com.sarmad.mealin.onboarding.SqlDelightOnboardingRepository
import com.sarmad.mealin.seam.AppLocale
import com.sarmad.mealin.settings.SettingsState
import com.sarmad.mealin.settings.SettingsStore
import com.sarmad.mealin.settings.SqlDelightSettingsRepository
import com.sarmad.mealin.weight.SqlDelightWeightRepository
import com.sarmad.mealin.weight.WeightIntent
import com.sarmad.mealin.weight.WeightState
import com.sarmad.mealin.weight.WeightStore
import java.util.Locale
import kotlin.time.Clock

private val DeepGreen = Color(0xFF01493E)
private val BrightGreen = Color(0xFF22C55E)

@Serializable
private enum class ProgressPage : NavKey {
    Weight,
    Settings,
    Goal,
    Personal,
}

@Composable
fun ProgressScreen(
    databases: InstalledDatabases,
    clock: Clock,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val weightHeld = storeHolder(key = "progress-weight") {
        val store = WeightStore(
            repository = SqlDelightWeightRepository(database = databases.user),
            clock = clock,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val settingsHeld = storeHolder(key = "progress-settings") {
        val store = SettingsStore(
            repository = SqlDelightSettingsRepository(database = databases.user),
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    var goalSession by rememberSaveable { mutableIntStateOf(0) }
    val goalHeld = storeHolder(key = "progress-goal-$goalSession") {
        val store = OnboardingStore(
            repository = SqlDelightOnboardingRepository(database = databases.user),
            locale = AppLocale(languageTag = Locale.getDefault().toLanguageTag()),
            clock = clock,
            returnAfterGoal = true,
            startingWeightLb = weightHeld.state.value.currentWeightLb,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val weightState by weightHeld.state.collectAsState()
    val settingsState by settingsHeld.state.collectAsState()
    val goalState by goalHeld.state.collectAsState()
    val backStack = rememberNavBackStack(ProgressPage.Weight)
    PopInnerStackOnTabReset { backStack.popToRoot() }
    val onWeightIntent: (WeightIntent) -> Unit = weightHeld::apply
    val onGoalIntent: (OnboardingIntent) -> Unit = goalHeld::apply
    var handledGoalSession by rememberSaveable { mutableIntStateOf(-1) }
    LaunchedEffect(goalSession, goalState.goalReturned) {
        if (!goalState.goalReturned || handledGoalSession == goalSession) {
            return@LaunchedEffect
        }
        handledGoalSession = goalSession
        weightHeld.applyJoin(
            WeightIntent.SetGoal(
                goal = goalState.goal,
                targetWeightLb = goalState.storedTargetLb,
                calorieBudget = goalState.calorieBudget,
            ),
        )
        backStack.popToRoot()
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
                entry(ProgressPage.Weight) {
                    WeightPage(
                        state = weightState,
                        onIntent = onWeightIntent,
                        onSettings = { backStack.add(ProgressPage.Settings) },
                    )
                }
                entry(ProgressPage.Settings) {
                    SettingsPage(
                        state = weightState,
                        onGoal = {
                            goalSession += 1
                            backStack.add(ProgressPage.Goal)
                        },
                        onPersonal = { backStack.add(ProgressPage.Personal) },
                        onBack = { backStack.pop() },
                    )
                }
                entry(ProgressPage.Goal) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        OutlinedButton(
                            onClick = { backStack.pop() },
                            modifier = Modifier
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                                .testTag("progress-back"),
                        ) {
                            Text(text = stringResource(R.string.progress_back))
                        }
                        GoalScreen(
                            state = goalState,
                            onIntent = onGoalIntent,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                entry(ProgressPage.Personal) {
                    PersonalPage(
                        state = settingsState,
                        onBack = { backStack.pop() },
                    )
                }
            },
        )
    }
}

@Composable
private fun WeightPage(
    state: WeightState,
    onIntent: (WeightIntent) -> Unit,
    onSettings: () -> Unit,
) {
    var typed by remember { mutableStateOf("") }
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
            text = stringResource(R.string.home_place_progress),
            modifier = Modifier.testTag("home-place-page-progress"),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        StoredLine(
            label = stringResource(R.string.progress_weight),
            value = state.currentWeightLb.toString(),
            tag = "progress-weight",
        )
        StoredLine(
            label = stringResource(R.string.progress_goal),
            value = state.goal.orEmpty(),
            tag = "progress-goal",
        )
        StoredLine(
            label = stringResource(R.string.progress_target),
            value = state.targetWeightLb.toString(),
            tag = "progress-target",
        )
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("progress-weight-field"),
            label = { Text(text = stringResource(R.string.progress_pounds)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
        )
        Button(
            onClick = {
                val pounds = typed.toIntOrNull() ?: return@Button
                if (pounds < 1) {
                    return@Button
                }
                onIntent(
                    WeightIntent.WeighIn(
                        weightLb = pounds,
                        goalId = null,
                        updateCurrent = false,
                    ),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("progress-log"),
        ) {
            Text(text = stringResource(R.string.progress_log))
        }
        OutlinedButton(
            onClick = onSettings,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("progress-settings"),
        ) {
            Text(text = stringResource(R.string.progress_settings))
        }
    }
}

@Composable
private fun SettingsPage(
    state: WeightState,
    onGoal: () -> Unit,
    onPersonal: () -> Unit,
    onBack: () -> Unit,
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
            text = stringResource(R.string.progress_settings),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        StoredLine(
            label = stringResource(R.string.progress_weight),
            value = state.currentWeightLb.toString(),
            tag = "progress-settings-weight",
        )
        StoredLine(
            label = stringResource(R.string.progress_goal),
            value = state.goal.orEmpty(),
            tag = "progress-settings-goal",
        )
        StoredLine(
            label = stringResource(R.string.progress_target),
            value = state.targetWeightLb.toString(),
            tag = "progress-settings-target",
        )
        Button(
            onClick = onGoal,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("progress-change-goal"),
        ) {
            Text(text = stringResource(R.string.progress_change_goal))
        }
        OutlinedButton(
            onClick = onPersonal,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("progress-personal"),
        ) {
            Text(text = stringResource(R.string.progress_personal))
        }
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("progress-back"),
        ) {
            Text(text = stringResource(R.string.progress_back))
        }
    }
}

@Composable
private fun PersonalPage(
    state: SettingsState,
    onBack: () -> Unit,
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
            text = stringResource(R.string.progress_personal),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        StoredLine(
            label = stringResource(R.string.progress_gender),
            value = state.gender.orEmpty(),
            tag = "progress-gender",
        )
        StoredLine(
            label = stringResource(R.string.progress_age),
            value = state.ageYears?.toString().orEmpty(),
            tag = "progress-age",
        )
        StoredLine(
            label = stringResource(R.string.progress_height),
            value = state.heightCm.toString(),
            tag = "progress-height",
        )
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("progress-back"),
        ) {
            Text(text = stringResource(R.string.progress_back))
        }
    }
}

@Composable
private fun StoredLine(
    label: String,
    value: String,
    tag: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            modifier = Modifier.testTag(tag),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
