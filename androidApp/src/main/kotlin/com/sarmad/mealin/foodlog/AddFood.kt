package com.sarmad.mealin.foodlog

// Product: docs/decisions/2026-12-09-add-food-reads-the-stored-day.md
// The screen reads FoodLogState and FoodShelves. It does not calculate calories.

import com.sarmad.mealin.customfood.CustomMealStore
import com.sarmad.mealin.customfood.FoodShelves
import com.sarmad.mealin.customfood.SqlDelightCustomFoodRepository
import com.sarmad.mealin.customfood.SqlDelightCustomMealRepository
import com.sarmad.mealin.customfood.foodShelves
import com.sarmad.mealin.db.InstalledDatabases
import kotlin.time.Clock

fun addFoodStore(databases: InstalledDatabases): FoodLogStore {
    return FoodLogStore(
        search = SqlDelightFoodSearch(database = databases.catalog),
        meals = SqlDelightMealLogRepository(
            catalog = databases.catalog,
            user = databases.user,
        ),
        clock = Clock.System,
    )
}

fun readFoodShelves(databases: InstalledDatabases): FoodShelves {
    return foodShelves(
        foods = SqlDelightCustomFoodRepository(user = databases.user).allFoods(),
        meals = CustomMealStore(
            meals = SqlDelightCustomMealRepository(
                catalog = databases.catalog,
                user = databases.user,
            ),
            clock = Clock.System,
        ).meals(),
    )
}
