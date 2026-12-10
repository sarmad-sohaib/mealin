package com.sarmad.mealin.water

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Tracker: docs/decisions/2026-12-10-water-tracker-edits-a-container.md
// The totals on screen are already on WaterState. This file does not add them.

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R

private val DeepGreen = Color(0xFF01493E)
private val BrightGreen = Color(0xFF22C55E)

private enum class WaterPage {
    Tracker,
    Settings,
}

@Composable
fun WaterScreen(
    state: WaterState,
    onIntent: (WaterIntent) -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
    reduceMotion: Boolean = false,
) {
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
        var page by rememberSaveable { mutableStateOf(WaterPage.Tracker) }
        var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
        var draft by rememberSaveable { mutableStateOf("") }
        val motion = MaterialTheme.motionScheme
        AnimatedContent(
            targetState = page,
            modifier = modifier.fillMaxSize(),
            transitionSpec = { waterTransition(reduceMotion = reduceMotion, motion = motion) },
            label = "water-page",
        ) { current ->
            when (current) {
                WaterPage.Tracker -> WaterTracker(
                    state = state,
                    onIntent = onIntent,
                    onOpen = onOpen,
                    onBack = onBack,
                    onSettings = {
                        editingId = null
                        draft = ""
                        page = WaterPage.Settings
                    },
                )
                WaterPage.Settings -> WaterSettings(
                    state = state,
                    editingId = editingId,
                    draft = draft,
                    onDraft = { draft = it },
                    onEdit = { containerId ->
                        editingId = containerId
                        draft = ""
                    },
                    onSave = {
                        val containerId = editingId ?: return@WaterSettings
                        val container = state.containers.find { row -> row.id == containerId }
                            ?: return@WaterSettings
                        val millilitres = draft.toIntOrNull() ?: return@WaterSettings
                        onIntent(
                            WaterIntent.EditContainer(
                                containerId = container.id,
                                name = container.name,
                                millilitres = millilitres,
                            ),
                        )
                        editingId = null
                        draft = ""
                        page = WaterPage.Tracker
                    },
                    onBack = {
                        editingId = null
                        draft = ""
                        page = WaterPage.Tracker
                    },
                )
            }
        }
    }
}

@Composable
private fun WaterTracker(
    state: WaterState,
    onIntent: (WaterIntent) -> Unit,
    onOpen: (String) -> Unit,
    onBack: (() -> Unit)?,
    onSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.testTag("today-back"),
            ) {
                Text(text = stringResource(R.string.home_back))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.water_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(
                onClick = onSettings,
                modifier = Modifier.testTag("water-settings"),
            ) {
                Text(text = stringResource(R.string.water_settings))
            }
        }
        Text(
            text = state.consumedMillilitres.toString(),
            modifier = Modifier.testTag("today-page-water"),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(
            text = stringResource(R.string.water_consumed, state.consumedMillilitres),
            modifier = Modifier.testTag("water-consumed"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.water_goal, state.goalMillilitres),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.water_remaining, state.remainingMillilitres),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.containers.forEach { container ->
            key(container.id) {
                ContainerRow(
                    container = container,
                    selected = container.id == state.selectedContainerId,
                    onIntent = onIntent,
                )
            }
        }
        Button(
            onClick = { onIntent(WaterIntent.LogWater) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.water_log))
        }
        OpenButton(
            label = stringResource(R.string.water_open_onboarding),
            onClick = { onOpen("onboarding") },
        )
        OpenButton(
            label = stringResource(R.string.water_open_food),
            onClick = { onOpen("food") },
        )
        OpenButton(
            label = stringResource(R.string.water_open_bookmarks),
            onClick = { onOpen("bookmarks") },
        )
    }
}

@Composable
private fun WaterSettings(
    state: WaterState,
    editingId: Long?,
    draft: String,
    onDraft: (String) -> Unit,
    onEdit: (Long) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    val editing = state.containers.find { container -> container.id == editingId }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.testTag("water-settings-back"),
        ) {
            Text(text = stringResource(R.string.home_back))
        }
        Text(
            text = stringResource(R.string.water_settings),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (editing != null) {
            Text(
                text = stringResource(R.string.water_container, editing.name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = draft,
                onValueChange = { value -> onDraft(value.filter(Char::isDigit)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("water-container-size"),
                label = { Text(text = stringResource(R.string.water_size)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            Button(
                onClick = onSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("water-save-container"),
            ) {
                Text(text = stringResource(R.string.water_save))
            }
        }
        state.containers.forEach { container ->
            key(container.id) {
                TextButton(
                    onClick = { onEdit(container.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("water-edit-${container.id}"),
                ) {
                    Text(text = stringResource(R.string.water_container, container.name))
                }
            }
        }
    }
}

@Composable
private fun ContainerRow(
    container: WaterContainer,
    selected: Boolean,
    onIntent: (WaterIntent) -> Unit,
) {
    val labelRes = if (selected) {
        R.string.water_container_selected
    } else {
        R.string.water_container
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
            )
            .clickable {
                onIntent(WaterIntent.SelectContainer(containerId = container.id))
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("water-container-${container.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(labelRes, container.name),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = container.millilitres.toString(),
            modifier = Modifier.testTag("water-container-ml-${container.id}"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun OpenButton(
    label: String,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = label)
    }
}

private fun waterTransition(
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
