package com.sarmad.mealin.customfood

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The meal line is the selected type. This file does not calculate calories.

import androidx.annotation.StringRes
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.foodlog.SqlDelightFoodSearch
import kotlin.time.Clock
import kotlinx.coroutines.launch

@Composable
fun CreateMealScreen(
    databases: InstalledDatabases,
    mealType: String,
    @StringRes mealLabel: Int,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val store = remember(databases) {
        CreateMealStore(
            search = SqlDelightFoodSearch(database = databases.catalog),
            meals = SqlDelightCustomMealRepository(
                catalog = databases.catalog,
                user = databases.user,
            ),
            clock = Clock.System,
        )
    }
    val state by store.state.collectAsState()
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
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
            text = stringResource(R.string.create_meal),
            modifier = Modifier.testTag("create-meal-title"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create-meal-back"),
        ) {
            Text(text = stringResource(R.string.home_back))
        }
        Text(
            text = stringResource(mealLabel),
            modifier = Modifier.testTag("create-meal-type"),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create-meal-name"),
            label = { Text(text = stringResource(R.string.create_name)) },
            singleLine = true,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("create-meal-query"),
                label = { Text(text = stringResource(R.string.food_query)) },
                singleLine = true,
            )
            Button(
                onClick = {
                    scope.launch {
                        store.apply(
                            CreateMealIntent.Search(
                                query = query,
                                offset = 0,
                                limit = 10,
                            ),
                        )
                    }
                },
                modifier = Modifier.testTag("create-meal-search"),
            ) {
                Text(text = stringResource(R.string.food_search))
            }
        }
        state.results.forEach { hit ->
            Text(
                text = hit.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable {
                        scope.launch {
                            store.apply(CreateMealIntent.AddFood(foodId = hit.id))
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 18.dp)
                    .testTag("create-meal-result"),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        state.foods.forEach { food ->
            Text(
                text = food.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create-meal-food"),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Button(
            onClick = {
                scope.launch {
                    store.apply(
                        CreateMealIntent.Save(
                            name = name,
                            mealType = mealType,
                        ),
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create-meal-save"),
        ) {
            Text(text = stringResource(R.string.create_save_meal))
        }
    }
}
