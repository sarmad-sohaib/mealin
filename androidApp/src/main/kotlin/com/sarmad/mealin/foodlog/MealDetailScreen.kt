package com.sarmad.mealin.foodlog

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Detail: docs/decisions/2026-12-10-meal-detail-reads-the-stored-foods.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The calorie line is the stored food. This file does not scale it.

import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R

@Composable
fun MealDetailScreen(
    title: String,
    state: MealDetailState,
    onIntent: (MealDetailIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.testTag("today-back"),
        ) {
            Text(text = stringResource(R.string.home_back))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = state.calories.toString(),
            modifier = Modifier.testTag("today-page-meal"),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        state.foods.forEach { food ->
            MealFoodRow(
                food = food,
                onIntent = onIntent,
            )
        }
    }
}

@Composable
private fun MealFoodRow(
    food: MealFoodLine,
    onIntent: (MealDetailIntent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = food.name,
            modifier = Modifier.testTag("meal-food-name"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = food.quantityText,
            modifier = Modifier.testTag("meal-food-quantity"),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.food_kcal, food.calories),
            modifier = Modifier.testTag("meal-food-calories"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(
                onClick = {
                    onIntent(MealDetailIntent.Decrease(foodLogId = food.foodLogId))
                },
                modifier = Modifier.testTag("meal-food-less"),
            ) {
                Text(text = stringResource(R.string.food_less))
            }
            TextButton(
                onClick = {
                    onIntent(MealDetailIntent.Increase(foodLogId = food.foodLogId))
                },
                modifier = Modifier.testTag("meal-food-more"),
            ) {
                Text(text = stringResource(R.string.food_more))
            }
            TextButton(
                onClick = {
                    onIntent(MealDetailIntent.Remove(foodLogId = food.foodLogId))
                },
                modifier = Modifier.testTag("meal-food-remove"),
            ) {
                Text(text = stringResource(R.string.food_remove))
            }
        }
    }
}
