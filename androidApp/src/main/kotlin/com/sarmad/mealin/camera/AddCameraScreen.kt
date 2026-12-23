package com.sarmad.mealin.camera

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Camera: docs/decisions/2026-12-11-add-opens-camera-and-describe.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The calorie line is logged.calories. This file does not calculate it.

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sarmad.mealin.hold.StoreBinding
import com.sarmad.mealin.hold.storeHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R
import com.sarmad.mealin.db.InstalledDatabases
import kotlin.time.Clock
import com.sarmad.mealin.recognizer.RecognizerError
import com.sarmad.mealin.recognizer.RecognizerResult

@Composable
fun AddCameraScreen(
    databases: InstalledDatabases,
    clock: Clock,
    mealType: String,
    onBack: () -> Unit,
    onLogged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val held = storeHolder(key = "add-camera") {
        val store = makeCameraStore(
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
    var prompt by remember { mutableStateOf("") }
    LaunchedEffect(state.logged?.foodLogId) {
        if (state.logged != null) {
            onLogged()
        }
    }
    val foods = state.result as? RecognizerResult.Foods
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.camera_heading),
            modifier = Modifier.testTag("camera-heading"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("camera-back"),
        ) {
            Text(text = stringResource(R.string.home_back))
        }
        OutlinedTextField(
            value = prompt,
            onValueChange = { updated ->
                prompt = updated
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("camera-prompt"),
            label = { Text(text = stringResource(R.string.camera_describe)) },
            singleLine = true,
        )
        Button(
            onClick = {
                held.apply(CameraIntent.Describe(prompt = prompt))
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("camera-analyze"),
        ) {
            Text(text = stringResource(R.string.camera_analyze))
        }
        Button(
            onClick = {
                held.apply(CameraIntent.Scan(photo = recordedCameraPhoto()))
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("camera-scan"),
        ) {
            Text(text = stringResource(R.string.camera_scan))
        }
        if (foods != null) {
            Text(
                text = foods.combinedName,
                modifier = Modifier.testTag("camera-food-name"),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Button(
                onClick = {
                    held.apply(CameraIntent.Log(mealType = mealType))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("camera-log"),
            ) {
                Text(text = stringResource(R.string.food_log))
            }
        }
        val failed = state.result as? RecognizerResult.Failed
        if (failed != null) {
            Text(
                text = stringResource(failureLabel(failed.code)),
                modifier = Modifier.testTag("camera-failure"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
        val logged = state.logged
        if (logged != null) {
            Text(
                text = stringResource(R.string.food_kcal, logged.calories),
                modifier = Modifier.testTag("camera-logged-calories"),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

private fun failureLabel(code: RecognizerError): Int {
    return when (code) {
        RecognizerError.NoFood -> R.string.camera_no_food
        RecognizerError.InvalidNutrition -> R.string.camera_invalid
        RecognizerError.Unreadable -> R.string.camera_unreadable
        RecognizerError.Transport -> R.string.camera_transport
    }
}
