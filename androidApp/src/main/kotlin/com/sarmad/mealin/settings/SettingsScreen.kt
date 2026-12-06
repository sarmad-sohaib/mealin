package com.sarmad.mealin.settings

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Pattern: docs/examples/android-log-water.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Water unit: docs/decisions/2026-12-06-settings-screen-shows-the-water-unit-code.md

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R

@Composable
fun SettingsScreen(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val waterUnit = state.waterUnit
        if (waterUnit != null) {
            Button(
                onClick = {
                    onIntent(SettingsIntent.SetWaterUnit(unit = waterUnit))
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.settings_water_unit, waterUnit))
            }
        }
        val languageCode = state.languageCode
        if (languageCode != null) {
            Text(text = stringResource(R.string.settings_language, languageCode))
        }
    }
}
