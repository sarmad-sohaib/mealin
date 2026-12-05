package com.sarmad.mealin.foodlog

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Row calories: docs/decisions/2026-12-05-food-row-shows-logged-calories.md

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
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R

@Composable
fun FoodScreen(
    state: FoodLogState,
    onIntent: (FoodLogIntent) -> Unit,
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
        state.results.forEach { hit ->
            key(hit.id) {
                FoodRow(
                    hit = hit,
                    logged = state.logged,
                )
            }
        }
        Button(
            onClick = {
                val logged = state.logged ?: return@Button
                onIntent(
                    FoodLogIntent.LogMeal(
                        mealType = "breakfast",
                        foodId = logged.foodId,
                        servingId = logged.servingId,
                        quantity = logged.quantity,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.food_log))
        }
    }
}

@Composable
private fun FoodRow(
    hit: FoodSearchHit,
    logged: LoggedFood?,
) {
    Text(text = hit.name)
    if (logged != null && logged.foodId == hit.id) {
        Text(text = stringResource(R.string.food_kcal, logged.calories))
    }
}
