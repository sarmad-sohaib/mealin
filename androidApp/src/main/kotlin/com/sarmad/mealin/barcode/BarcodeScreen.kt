package com.sarmad.mealin.barcode

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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

@Composable
fun BarcodeScreen(
    databases: InstalledDatabases,
    clock: Clock,
    mealType: String,
    onBack: () -> Unit,
    onLogged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val held = storeHolder(key = "barcode") {
        val probe = barcodeProbe(context)
        val store = makeBarcodeStore(
            databases = databases,
            context = context,
            probe = probe,
            clock = clock,
        )
        StoreBinding(
            model = store,
            state = store.state,
            applyIntent = store::apply,
        )
    }
    val state by held.state.collectAsState()
    LaunchedEffect(state.logged?.foodLogId) {
        if (state.logged != null) {
            onLogged()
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
            text = stringResource(R.string.barcode_title),
            modifier = Modifier.testTag("barcode-title"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("barcode-back"),
        ) {
            Text(text = stringResource(R.string.home_back))
        }
        Button(
            onClick = {
                held.apply(BarcodeIntent.Scan)
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("barcode-scan"),
        ) {
            Text(text = stringResource(R.string.barcode_scan))
        }
        if (state.name.isNotEmpty()) {
            Text(
                text = state.name,
                modifier = Modifier.testTag("barcode-food-name"),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Button(
                onClick = {
                    held.apply(BarcodeIntent.Log(mealType = mealType))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("barcode-log"),
            ) {
                Text(text = stringResource(R.string.food_log))
            }
        }
        val failure = state.failure
        if (failure != null) {
            Text(
                text = stringResource(failureLabel(failure)),
                modifier = Modifier.testTag("barcode-failure"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
        val logged = state.logged
        if (logged != null && logged.foodId == state.foodId && state.foodId != 0L) {
            Text(
                text = stringResource(R.string.food_kcal, logged.calories),
                modifier = Modifier.testTag("barcode-logged-calories"),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

private fun failureLabel(failure: BarcodeFailure): Int {
    return when (failure) {
        BarcodeFailure.BarcodeNotFound -> R.string.barcode_not_found
        BarcodeFailure.Unreadable -> R.string.barcode_unreadable
        BarcodeFailure.Transport -> R.string.barcode_transport
    }
}
