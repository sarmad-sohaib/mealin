package com.sarmad.mealin.barcode

// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// Composition root: docs/decisions/2026-11-27-constructor-injection.md

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import com.sarmad.mealin.customfood.CustomFoodStore
import com.sarmad.mealin.customfood.SqlDelightCustomFoodRepository
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.foodlog.SqlDelightFoodSearch
import com.sarmad.mealin.foodlog.SqlDelightMealLogRepository
import com.sarmad.mealin.seam.IncrementingIdGenerator
import com.sarmad.mealin.seam.androidHttpEngine
import com.sarmad.mealin.seam.mealHttpClient
import java.io.File
import kotlin.time.Clock

const val barcodeCodeExtra = "mealin.barcode.code"

const val barcodeBodyExtra = "mealin.barcode.body"

const val barcodeStampExtra = "mealin.barcode.stamp"

private const val catalogBarcodeFoodId = 2L

data class BarcodeProbe(
    val code: String?,
    val body: String?,
    val stamp: Boolean,
)

fun barcodeProbe(context: Context): BarcodeProbe {
    val intent = context.findActivity().intent
    val code = intent.getStringExtra(barcodeCodeExtra)?.trim()?.takeIf { value ->
        value.isNotEmpty()
    }
    return BarcodeProbe(
        code = code,
        body = intent.getStringExtra(barcodeBodyExtra),
        stamp = intent.getBooleanExtra(barcodeStampExtra, false) && code != null,
    )
}

fun stampCatalogUpc(
    context: Context,
    foodId: Long,
    code: String,
) {
    val file = File(context.filesDir, "catalog.db")
    check(file.isFile) { "Catalog copy is missing" }
    val database = SQLiteDatabase.openDatabase(
        file.absolutePath,
        null,
        SQLiteDatabase.OPEN_READWRITE,
    )
    database.use { opened ->
        val statement = opened.compileStatement(
            "UPDATE Food SET upcCode = ? WHERE id = ?",
        )
        statement.bindString(1, code)
        statement.bindLong(2, foodId)
        val changed = statement.executeUpdateDelete()
        check(changed == 1) { "Barcode stamp updated $changed catalog rows" }
        opened.rawQuery("PRAGMA wal_checkpoint(FULL)", null).close()
    }
}

fun makeBarcodeStore(
    databases: InstalledDatabases,
    context: Context,
    probe: BarcodeProbe,
): BarcodeStore {
    val foods = SqlDelightCustomFoodRepository(user = databases.user)
    val clock = Clock.System
    val scanner = if (probe.code != null) {
        val code = probe.code
        BarcodeScanner { code }
    } else {
        PlayBarcodeScanner(activity = context.findActivity())
    }
    val http = if (probe.code != null) {
        barcodeProbeClient(body = probe.body)
    } else {
        mealHttpClient(androidHttpEngine())
    }
    if (probe.stamp && probe.code != null) {
        stampCatalogUpc(
            context = context,
            foodId = catalogBarcodeFoodId,
            code = probe.code,
        )
    }
    return BarcodeStore(
        scanner = scanner,
        resolver = BarcodeResolver(
            catalog = databases.catalogDriver,
            user = databases.userDriver,
            foods = CustomFoodStore(
                foods = foods,
                ids = IncrementingIdGenerator(
                    start = barcodeFoodIdStart(foods = foods),
                ),
                clock = clock,
            ),
            userId = 1L,
            baseUrl = openFoodFactsBaseUrl,
            http = http,
        ),
        search = SqlDelightFoodSearch(database = databases.catalog),
        foods = foods,
        meals = SqlDelightMealLogRepository(
            catalog = databases.catalog,
            user = databases.user,
        ),
        storedLog = SqlDelightStoredFoodLog(user = databases.user),
        clock = clock,
    )
}

internal fun Context.findActivity(): Activity {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) {
            return current
        }
        current = current.baseContext
    }
    error("Barcode scan needs an activity")
}
