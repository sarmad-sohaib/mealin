package com.sarmad.mealin.water

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R

@Composable
fun WaterScreen(
    state: WaterState,
    onIntent: (WaterIntent) -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (String) -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.water_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.water_consumed, state.consumedMillilitres),
            modifier = Modifier.testTag("water-consumed"),
        )
        Text(text = stringResource(R.string.water_goal, state.goalMillilitres))
        Text(text = stringResource(R.string.water_remaining, state.remainingMillilitres))
        state.containers.forEach { container ->
            key(container.id) {
                ContainerButton(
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
        Button(
            onClick = { onOpen("onboarding") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.water_open_onboarding))
        }
        Button(
            onClick = { onOpen("food") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.water_open_food))
        }
        Button(
            onClick = { onOpen("bookmarks") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.water_open_bookmarks))
        }
    }
}

@Composable
private fun ContainerButton(
    container: WaterContainer,
    selected: Boolean,
    onIntent: (WaterIntent) -> Unit,
) {
    val labelRes = if (selected) {
        R.string.water_container_selected
    } else {
        R.string.water_container
    }
    Button(
        onClick = { onIntent(WaterIntent.SelectContainer(containerId = container.id)) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = stringResource(labelRes, container.name))
    }
}
