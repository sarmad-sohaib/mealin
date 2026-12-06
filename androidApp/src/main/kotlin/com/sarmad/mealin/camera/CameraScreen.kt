package com.sarmad.mealin.camera

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// expect/actual: docs/decisions/2026-11-27-expect-actual-catalog-copy.md
// Pattern: docs/examples/android-log-water.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Recognizer name: docs/decisions/2026-12-06-camera-screen-shows-the-recognizer-name.md
// There is no camera store. The screen shows combinedName and sends the prompt or the photo bytes.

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
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R
import com.sarmad.mealin.recognizer.RecognizerResult

@Composable
fun CameraScreen(
    state: CameraState,
    onIntent: (CameraIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var prompt by remember(state.prompt) { mutableStateOf(state.prompt) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.camera_describe))
        TextField(
            value = prompt,
            onValueChange = { updated ->
                prompt = updated
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                onIntent(CameraIntent.Describe(prompt = prompt))
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.camera_analyze))
        }
        Button(
            onClick = {
                onIntent(CameraIntent.Scan(photo = state.photo))
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.camera_scan))
        }
        val result = state.result
        if (result is RecognizerResult.Foods) {
            Text(text = stringResource(R.string.camera_food_name, result.combinedName))
        }
    }
}
