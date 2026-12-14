package com.sarmad.mealin.customfood

// Custom food rows: docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md
// Ids: docs/decisions/2026-11-30-locale-tag-and-long-ids.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md

import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.foodlog.FixedClock
import com.sarmad.mealin.foodlog.insertThreeFoodFixture
import com.sarmad.mealin.foodlog.tableNames
import com.sarmad.mealin.seam.IdGenerator
import com.sarmad.mealin.seam.IncrementingIdGenerator
import com.sarmad.mealin.seam.firstCustomFoodId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class CustomFoodTest {

    @Test
    fun creatingAFoodAssignsTheGeneratorIdAndTheFirstIdIs100001() {
        val clockInstant = Instant.fromEpochMilliseconds(1_700_000_000_000L)
        val opened = openFoods(
            ids = IncrementingIdGenerator(firstCustomFoodId),
            clockInstant = clockInstant,
        )
        val created = opened.store.create(kitchenOats())

        assertEquals(100_001L, created.id)
        assertEquals(1L, created.userId)
        assertEquals("Kitchen oats", created.name)
        assertEquals(150f, created.calories)
        assertEquals(5f, created.protein)
        assertEquals(27f, created.carbs)
        assertEquals(3f, created.fat)
        assertEquals(clockInstant.toEpochMilliseconds(), created.createdAt)
        assertEquals(clockInstant.toEpochMilliseconds(), created.updatedAt)
        assertEquals(89.0, opened.catalog.foodQueries.foodById(id = 2L).executeAsOne())
        assertNull(opened.catalog.foodQueries.foodById(id = 100_001L).executeAsOneOrNull())
        opened.close()
    }

    @Test
    fun anIdOf50FailsTheInsertAndLeavesCatalogFoodsUntouched() {
        val opened = openFoods(
            ids = IdGenerator { 50L },
            clockInstant = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        )

        assertFailsWith<IllegalArgumentException> {
            opened.store.create(kitchenOats())
        }

        assertNull(opened.store.food(id = 50L))
        assertEquals(89.0, opened.catalog.foodQueries.foodById(id = 2L).executeAsOne())
        assertNull(opened.catalog.foodQueries.foodById(id = 50L).executeAsOneOrNull())
        opened.close()
    }

    @Test
    fun aServingIsStoredOnTheCustomFood() {
        val opened = openFoods(
            ids = IncrementingIdGenerator(firstCustomFoodId),
            clockInstant = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        )
        val created = opened.store.create(kitchenOats())
        val serving = opened.store.saveServing(
            NewCustomServing(
                foodId = created.id,
                unitName = "Each",
                unitNamePlural = null,
                quantity = 1f,
                gramWeight = 1.18f,
                abbreviation = null,
            ),
        )
        val stored = opened.store.servings(foodId = created.id).single()

        assertEquals(created.id, stored.foodId)
        assertEquals(serving.id, stored.id)
        assertEquals("Each", stored.unitName)
        assertNull(stored.unitNamePlural)
        assertEquals(1f, stored.quantity)
        assertEquals(1.18f, stored.gramWeight)
        assertNull(stored.abbreviation)
        opened.close()
    }

    @Test
    fun nutrientRowsAreStoredWhenTheCustomFoodExists() {
        val clockInstant = Instant.fromEpochMilliseconds(1_700_000_000_000L)
        val opened = openFoods(
            ids = IncrementingIdGenerator(firstCustomFoodId),
            clockInstant = clockInstant,
        )
        val details = CustomNutrientInput(
            macros = CustomNutrientMacros(
                calories = 89f,
                fiber = 4f,
            ),
            minerals = CustomNutrientMinerals(
                calcium = 12f,
            ),
            vitamins = CustomNutrientVitamins(
                vitaminC = 3f,
            ),
            fattyAcids = CustomNutrientFattyAcids(
                omega3 = 1.5f,
            ),
        )

        assertEquals(false, opened.store.saveNutrients(foodId = 100_001L, details = details))
        assertNull(opened.store.nutrients(foodId = 100_001L))

        val created = opened.store.create(kitchenOats())
        assertEquals(true, opened.store.saveNutrients(foodId = created.id, details = details))
        val stored = opened.store.nutrients(foodId = created.id) ?: error("nutrients are missing")

        assertEquals(created.id, stored.macros.foodId)
        assertEquals(89f, stored.macros.calories)
        assertEquals(4f, stored.macros.fiber)
        assertEquals(clockInstant.toEpochMilliseconds(), stored.macros.createdAt)
        assertEquals(created.id, stored.minerals.foodId)
        assertEquals(12f, stored.minerals.calcium)
        assertEquals(created.id, stored.vitamins.foodId)
        assertEquals(3f, stored.vitamins.vitaminC)
        assertEquals(created.id, stored.fattyAcids.foodId)
        assertEquals(1.5f, stored.fattyAcids.omega3)
        opened.close()
    }

    @Test
    fun migrationFromTheActivityLogVersionCreatesCustomFoodTables() {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 0,
            newVersion = 5,
        )
        val before = tableNames(driver)
        assertTrue("CustomFood" !in before)
        assertTrue("CustomFoodMeasurement" !in before)
        assertTrue("CustomNutrientMacros" !in before)
        assertTrue("CustomNutrientMinerals" !in before)
        assertTrue("CustomNutrientVitamins" !in before)
        assertTrue("CustomNutrientFattyAcids" !in before)
        assertTrue("CustomMeal" !in before)
        assertTrue("CustomMealFood" !in before)

        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 5,
            newVersion = 6,
        )
        val after = tableNames(driver)

        assertTrue("CustomFood" in after)
        assertTrue("CustomFoodMeasurement" in after)
        assertTrue("CustomNutrientMacros" in after)
        assertTrue("CustomNutrientMinerals" in after)
        assertTrue("CustomNutrientVitamins" in after)
        assertTrue("CustomNutrientFattyAcids" in after)
        assertTrue("CustomMeal" in after)
        assertTrue("CustomMealFood" in after)
        // Forkue text ids: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
        assertEquals(8L, UserDatabase.Schema.version)
        driver.close()
    }
}

private fun kitchenOats(): NewCustomFood {
    return NewCustomFood(
        userId = 1L,
        name = "Kitchen oats",
        imageId = null,
        brand = null,
        calories = 150f,
        protein = 5f,
        carbs = 27f,
        fat = 3f,
        category = null,
        upcCode = null,
    )
}

private class OpenedFoods(
    val catalog: CatalogDatabase,
    val store: CustomFoodStore,
    private val closeBoth: () -> Unit,
) {
    fun close() = closeBoth()
}

private fun openFoods(
    ids: IdGenerator,
    clockInstant: Instant,
): OpenedFoods {
    val catalogDriver = inMemorySqlDriver()
    val userDriver = inMemorySqlDriver()
    CatalogDatabase.Schema.create(catalogDriver)
    UserDatabase.Schema.create(userDriver)
    insertThreeFoodFixture(catalogDriver)
    val store = CustomFoodStore(
        foods = SqlDelightCustomFoodRepository(
            user = UserDatabase(userDriver),
        ),
        ids = ids,
        clock = FixedClock(clockInstant),
    )
    return OpenedFoods(
        catalog = CatalogDatabase(catalogDriver),
        store = store,
        closeBoth = {
            catalogDriver.close()
            userDriver.close()
        },
    )
}
