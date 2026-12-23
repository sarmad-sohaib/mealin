package com.sarmad.mealin.foodlog

// Product: docs/decisions/2026-12-09-add-food-reads-the-stored-day.md
// Name search: docs/decisions/2026-12-19-open-food-facts-name-search-is-separate.md
// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// The screen reads FoodLogState and FoodShelves. It does not calculate calories.

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.sarmad.mealin.barcode.SqlDelightStoredFoodLog
import com.sarmad.mealin.barcode.barcodeFoodIdStart
import com.sarmad.mealin.barcode.openFoodFactsBaseUrl
import com.sarmad.mealin.customfood.CustomFoodStore
import com.sarmad.mealin.customfood.CustomMealStore
import com.sarmad.mealin.customfood.FoodShelves
import com.sarmad.mealin.customfood.SqlDelightCustomFoodRepository
import com.sarmad.mealin.customfood.SqlDelightCustomMealRepository
import com.sarmad.mealin.customfood.foodShelves
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.seam.IncrementingIdGenerator
import com.sarmad.mealin.seam.androidHttpEngine
import com.sarmad.mealin.seam.mealHttpClient
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

const val openFoodFactsLocalExtra = "mealin.off.local"

const val openFoodFactsBodyExtra = "mealin.off.body"

fun addFoodStore(
    databases: InstalledDatabases,
    context: Context,
    clock: Clock,
    io: CoroutineDispatcher = Dispatchers.IO,
): FoodLogStore {
    val foods = SqlDelightCustomFoodRepository(user = databases.user)
    return FoodLogStore(
        search = SqlDelightFoodSearch(database = databases.catalog),
        meals = SqlDelightMealLogRepository(
            catalog = databases.catalog,
            user = databases.user,
        ),
        clock = clock,
        nameSearch = HttpOpenFoodFactsNameSearch(
            baseUrl = openFoodFactsBaseUrl,
            http = nameSearchClient(context),
        ),
        customFoods = CustomFoodStore(
            foods = foods,
            ids = IncrementingIdGenerator(
                start = barcodeFoodIdStart(foods = foods),
            ),
            clock = clock,
        ),
        storedLog = SqlDelightStoredFoodLog(user = databases.user),
        userId = 1L,
        io = io,
    )
}

fun readFoodShelves(
    databases: InstalledDatabases,
    clock: Clock,
): FoodShelves {
    return foodShelves(
        foods = SqlDelightCustomFoodRepository(user = databases.user).allFoods(),
        meals = CustomMealStore(
            meals = SqlDelightCustomMealRepository(
                catalog = databases.catalog,
                user = databases.user,
            ),
            clock = clock,
        ).meals(),
    )
}

private fun nameSearchClient(context: Context) = if (usesLocalNameSearch(context)) {
    openFoodFactsProbeClient(body = nameSearchBody(context))
} else {
    mealHttpClient(androidHttpEngine())
}

private fun usesLocalNameSearch(context: Context): Boolean {
    return context.findAddActivity().intent.getBooleanExtra(openFoodFactsLocalExtra, false)
}

private fun nameSearchBody(context: Context): String? {
    return context.findAddActivity().intent.getStringExtra(openFoodFactsBodyExtra)
}

private fun Context.findAddActivity(): Activity {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) {
            return current
        }
        current = current.baseContext
    }
    error("Add food needs an activity")
}
