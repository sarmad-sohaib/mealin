package com.sarmad.mealin.settings

// Settings: docs/decisions/2026-12-15-today-opens-the-settings-destinations.md
// Back stack: docs/decisions/2026-12-15-official-navigation-owns-the-back-stack.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The codes and the stored numbers are already on the stores. This file does not convert them.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sarmad.mealin.hold.StoreBinding
import com.sarmad.mealin.hold.storeHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.sarmad.mealin.R
import com.sarmad.mealin.navigation.navMotion
import com.sarmad.mealin.navigation.pop
import kotlinx.serialization.Serializable
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.water.SqlDelightWaterRepository
import com.sarmad.mealin.water.WaterStore
import com.sarmad.mealin.weight.SqlDelightWeightRepository
import com.sarmad.mealin.weight.WeightState
import com.sarmad.mealin.weight.WeightStore
import kotlin.time.Clock

@Serializable
private enum class SettingsPage : NavKey {
    Hub,
    Personal,
    Language,
    Height,
    WeightUnit,
    Water,
    Weight,
    Theme,
}

@Composable
fun InstalledSettings(
    databases: InstalledDatabases,
    clock: Clock,
    reduceMotion: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settingsHeld = storeHolder(key = "installed-settings") {
        val store = SettingsStore(
            repository = SqlDelightSettingsRepository(database = databases.user),
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val waterHeld = storeHolder(key = "installed-settings-water") {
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
    val weightHeld = storeHolder(key = "installed-settings-weight") {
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
    val settingsState by settingsHeld.state.collectAsState()
    val waterState by waterHeld.state.collectAsState()
    val weightState by weightHeld.state.collectAsState()
    val theme = rememberInstalledTheme()
    val backStack = rememberNavBackStack(SettingsPage.Hub)
    val context = LocalContext.current
    val onIntent: (SettingsIntent) -> Unit = settingsHeld::apply
    val transition = navMotion(
        reduceMotion = reduceMotion,
        motion = MaterialTheme.motionScheme,
    )
    NavDisplay(
        backStack = backStack,
        modifier = modifier.fillMaxSize(),
        transitionSpec = transition,
        popTransitionSpec = transition,
        onBack = {
            if (backStack.lastOrNull() == SettingsPage.Hub) {
                onBack()
            } else {
                backStack.pop()
            }
        },
        entryProvider = entryProvider {
            entry(SettingsPage.Hub) {
                SettingsHub(
                    state = settingsState,
                    theme = theme,
                    onPersonal = { backStack.add(SettingsPage.Personal) },
                    onLanguage = { backStack.add(SettingsPage.Language) },
                    onHeight = { backStack.add(SettingsPage.Height) },
                    onWeightUnit = { backStack.add(SettingsPage.WeightUnit) },
                    onWater = { backStack.add(SettingsPage.Water) },
                    onWeight = { backStack.add(SettingsPage.Weight) },
                    onTheme = { backStack.add(SettingsPage.Theme) },
                    onBack = onBack,
                )
            }
            entry(SettingsPage.Personal) {
                PersonalPage(
                    state = settingsState,
                    onBack = { backStack.pop() },
                )
            }
            entry(SettingsPage.Language) {
                ChoicePage(
                    title = stringResource(R.string.settings_language_title),
                    value = settingsState.languageCode.orEmpty(),
                    valueTag = "settings-language",
                    firstCode = "en",
                    firstTag = "settings-language-en",
                    secondCode = "es",
                    secondTag = "settings-language-es",
                    onChoose = { code ->
                        onIntent(SettingsIntent.SetLanguage(languageCode = code))
                    },
                    onBack = { backStack.pop() },
                )
            }
            entry(SettingsPage.Height) {
                ChoicePage(
                    title = stringResource(R.string.settings_height_title),
                    value = settingsState.heightUnit.orEmpty(),
                    valueTag = "settings-height-unit",
                    firstCode = "cm",
                    firstTag = "settings-height-cm",
                    secondCode = "ft",
                    secondTag = "settings-height-ft",
                    onChoose = { code ->
                        onIntent(SettingsIntent.SetHeightUnit(unit = code))
                    },
                    onBack = { backStack.pop() },
                )
            }
            entry(SettingsPage.WeightUnit) {
                ChoicePage(
                    title = stringResource(R.string.settings_weight_unit_title),
                    value = settingsState.weightUnit.orEmpty(),
                    valueTag = "settings-weight-unit",
                    firstCode = "lb",
                    firstTag = "settings-weight-lb",
                    secondCode = "kg",
                    secondTag = "settings-weight-kg",
                    onChoose = { code ->
                        onIntent(SettingsIntent.SetWeightUnit(unit = code))
                    },
                    onBack = { backStack.pop() },
                )
            }
            entry(SettingsPage.Water) {
                ChoicePage(
                    title = stringResource(R.string.settings_water_title),
                    value = settingsState.waterUnit.orEmpty(),
                    valueTag = "settings-water-unit",
                    firstCode = "ml",
                    firstTag = "settings-water-ml",
                    secondCode = "oz",
                    secondTag = "settings-water-oz",
                    onChoose = { code ->
                        onIntent(SettingsIntent.SetWaterUnit(unit = code))
                    },
                    onBack = { backStack.pop() },
                    count = waterState.goalMillilitres,
                    countTag = "settings-water-goal",
                )
            }
            entry(SettingsPage.Weight) {
                WeightPage(
                    settings = settingsState,
                    weight = weightState,
                    onBack = { backStack.pop() },
                )
            }
            entry(SettingsPage.Theme) {
                ChoicePage(
                    title = stringResource(R.string.settings_dark_mode),
                    value = theme,
                    valueTag = "settings-theme",
                    firstCode = installedLightTheme,
                    firstTag = "settings-theme-light",
                    secondCode = installedDarkTheme,
                    secondTag = "settings-theme-dark",
                    onChoose = { code ->
                        setInstalledTheme(context = context, theme = code)
                    },
                    onBack = { backStack.pop() },
                )
            }
        },
    )
}

@Composable
private fun SettingsHub(
    state: SettingsState,
    theme: String,
    onPersonal: () -> Unit,
    onLanguage: () -> Unit,
    onHeight: () -> Unit,
    onWeightUnit: () -> Unit,
    onWater: () -> Unit,
    onWeight: () -> Unit,
    onTheme: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.testTag("today-back"),
        ) {
            Text(text = stringResource(R.string.home_back))
        }
        Text(
            text = stringResource(R.string.home_settings),
            modifier = Modifier.testTag("today-page-settings"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        DestinationRow(
            title = stringResource(R.string.settings_personal),
            openTag = "settings-open-personal",
            onOpen = onPersonal,
        )
        DestinationRow(
            title = stringResource(R.string.settings_language_title),
            value = state.languageCode.orEmpty(),
            valueTag = "settings-language",
            openTag = "settings-open-language",
            onOpen = onLanguage,
        )
        DestinationRow(
            title = stringResource(R.string.settings_height_title),
            value = state.heightUnit.orEmpty(),
            valueTag = "settings-height-unit",
            openTag = "settings-open-height",
            onOpen = onHeight,
        )
        DestinationRow(
            title = stringResource(R.string.settings_weight_unit_title),
            value = state.weightUnit.orEmpty(),
            valueTag = "settings-weight-unit",
            openTag = "settings-open-weight-unit",
            onOpen = onWeightUnit,
        )
        DestinationRow(
            title = stringResource(R.string.settings_water_title),
            value = state.waterUnit.orEmpty(),
            valueTag = "settings-water-unit",
            openTag = "settings-open-water",
            onOpen = onWater,
        )
        DestinationRow(
            title = stringResource(R.string.settings_weight_settings),
            openTag = "settings-open-weight",
            onOpen = onWeight,
        )
        DestinationRow(
            title = stringResource(R.string.settings_dark_mode),
            value = theme,
            valueTag = "settings-theme",
            openTag = "settings-open-theme",
            onOpen = onTheme,
        )
    }
}

@Composable
private fun PersonalPage(
    state: SettingsState,
    onBack: () -> Unit,
) {
    PageColumn {
        PageBack(onBack = onBack)
        PageTitle(title = stringResource(R.string.settings_personal))
        CodeLine(
            code = state.gender.orEmpty(),
            tag = "settings-gender",
        )
        CountLine(
            value = state.ageYears ?: 0,
            tag = "settings-age",
        )
        CountLine(
            value = state.heightCm,
            tag = "settings-height",
        )
        CodeLine(
            code = state.heightUnit.orEmpty(),
            tag = "settings-height-unit",
        )
    }
}

@Composable
private fun WeightPage(
    settings: SettingsState,
    weight: WeightState,
    onBack: () -> Unit,
) {
    PageColumn {
        PageBack(onBack = onBack)
        PageTitle(title = stringResource(R.string.settings_weight_settings))
        CodeLine(
            code = settings.weightUnit.orEmpty(),
            tag = "settings-weight-unit",
        )
        CountLine(
            value = weight.currentWeightLb,
            tag = "settings-weight-current",
        )
        CountLine(
            value = weight.targetWeightLb,
            tag = "settings-weight-target",
        )
        val goal = weight.goal
        if (!goal.isNullOrBlank()) {
            CodeLine(
                code = goal,
                tag = "settings-weight-goal",
            )
        }
    }
}

@Composable
private fun ChoicePage(
    title: String,
    value: String,
    valueTag: String,
    firstCode: String,
    firstTag: String,
    secondCode: String,
    secondTag: String,
    onChoose: (String) -> Unit,
    onBack: () -> Unit,
    count: Int? = null,
    countTag: String? = null,
) {
    PageColumn {
        PageBack(onBack = onBack)
        PageTitle(title = title)
        CodeLine(
            code = value,
            tag = valueTag,
        )
        if (count != null && countTag != null) {
            CountLine(
                value = count,
                tag = countTag,
            )
        }
        ChoiceButton(
            code = firstCode,
            tag = firstTag,
            onClick = { onChoose(firstCode) },
        )
        ChoiceButton(
            code = secondCode,
            tag = secondTag,
            onClick = { onChoose(secondCode) },
        )
    }
}

@Composable
private fun PageColumn(
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Composable
private fun PageBack(onBack: () -> Unit) {
    OutlinedButton(
        onClick = onBack,
        modifier = Modifier.testTag("settings-back"),
    ) {
        Text(text = stringResource(R.string.settings_back))
    }
}

@Composable
private fun PageTitle(title: String) {
    Text(
        text = title,
        modifier = Modifier.testTag("settings-page"),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun DestinationRow(
    title: String,
    openTag: String,
    onOpen: () -> Unit,
    value: String? = null,
    valueTag: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = onOpen,
            modifier = Modifier
                .weight(1f)
                .testTag(openTag),
        ) {
            Text(text = title)
        }
        if (value != null && valueTag != null) {
            CodeLine(
                code = value,
                tag = valueTag,
            )
        }
    }
}

@Composable
private fun ChoiceButton(
    code: String,
    tag: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    ) {
        Text(text = stringResource(R.string.settings_value, code))
    }
}

@Composable
private fun CodeLine(
    code: String,
    tag: String,
) {
    Text(
        text = stringResource(R.string.settings_value, code),
        modifier = Modifier.testTag(tag),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun CountLine(
    value: Int,
    tag: String,
) {
    Text(
        text = value.toString(),
        modifier = Modifier.testTag(tag),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
}
