package com.sarmad.mealin.home

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Pattern: docs/examples/android-log-water.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md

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
fun HomeScreen(
    state: HomeDayState,
    onIntent: (HomeDayIntent) -> Unit,
    onMealShortcut: (mealType: String) -> Unit,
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
        Text(text = stringResource(R.string.home_eaten, state.eaten))
        Text(text = stringResource(R.string.home_burned, state.burned))
        Text(text = stringResource(R.string.home_remaining, state.remaining))
        MealShortcut(
            labelRes = R.string.home_breakfast,
            calories = state.breakfast,
            mealType = "breakfast",
            onMealShortcut = onMealShortcut,
        )
        MealShortcut(
            labelRes = R.string.home_lunch,
            calories = state.lunch,
            mealType = "lunch",
            onMealShortcut = onMealShortcut,
        )
        MealShortcut(
            labelRes = R.string.home_dinner,
            calories = state.dinner,
            mealType = "dinner",
            onMealShortcut = onMealShortcut,
        )
        MealShortcut(
            labelRes = R.string.home_snacks,
            calories = state.snacks,
            mealType = "snack",
            onMealShortcut = onMealShortcut,
        )
        Text(text = stringResource(R.string.home_water, state.waterMillilitres))
        Button(
            onClick = { onIntent(HomeDayIntent.ShowDay(date = state.date)) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.home_show_day))
        }
    }
}

@Composable
private fun MealShortcut(
    labelRes: Int,
    calories: Int,
    mealType: String,
    onMealShortcut: (mealType: String) -> Unit,
) {
    Button(
        onClick = { onMealShortcut(mealType) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = stringResource(labelRes, calories))
    }
}
