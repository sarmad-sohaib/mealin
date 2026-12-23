package com.sarmad.mealin.customfood

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The fields are the numbers the person typed. This file does not calculate calories.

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R
import com.sarmad.mealin.db.InstalledDatabases
import kotlin.time.Clock

private const val guestUserId = 1L

@Composable
fun CreateFoodScreen(
    databases: InstalledDatabases,
    clock: Clock,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val held = storeHolder(key = "create-food") {
        val store = CreateFoodStore(
            foods = SqlDelightCustomFoodRepository(user = databases.user),
            clock = clock,
            userId = guestUserId,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val state by held.state.collectAsState()
    var name by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var serving by remember { mutableStateOf("") }
    LaunchedEffect(state.savedName) {
        if (state.savedName.isNotEmpty()) {
            onSaved()
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.create_food),
            modifier = Modifier.testTag("create-food-title"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create-food-back"),
        ) {
            Text(text = stringResource(R.string.home_back))
        }
        NumberField(
            value = name,
            onValue = { name = it },
            label = R.string.create_name,
            tag = "create-food-name",
            number = false,
        )
        NumberField(
            value = calories,
            onValue = { calories = it },
            label = R.string.create_calories,
            tag = "create-food-calories",
            number = true,
        )
        NumberField(
            value = protein,
            onValue = { protein = it },
            label = R.string.create_protein,
            tag = "create-food-protein",
            number = true,
        )
        NumberField(
            value = carbs,
            onValue = { carbs = it },
            label = R.string.create_carbs,
            tag = "create-food-carbs",
            number = true,
        )
        NumberField(
            value = fat,
            onValue = { fat = it },
            label = R.string.create_fat,
            tag = "create-food-fat",
            number = true,
        )
        NumberField(
            value = serving,
            onValue = { serving = it },
            label = R.string.create_serving,
            tag = "create-food-serving",
            number = true,
        )
        Button(
            onClick = {
                held.apply(
                    CreateFoodIntent.Save(
                        name = name,
                        calories = calories.toFloatOrNull() ?: -1f,
                        protein = protein.toFloatOrNull() ?: -1f,
                        carbs = carbs.toFloatOrNull() ?: -1f,
                        fat = fat.toFloatOrNull() ?: -1f,
                        servingQuantity = serving.toFloatOrNull() ?: -1f,
                    ),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create-food-save"),
        ) {
            Text(text = stringResource(R.string.create_save_food))
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    onValue: (String) -> Unit,
    label: Int,
    tag: String,
    number: Boolean,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        label = { Text(text = stringResource(label)) },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text,
        ),
        singleLine = true,
    )
}
