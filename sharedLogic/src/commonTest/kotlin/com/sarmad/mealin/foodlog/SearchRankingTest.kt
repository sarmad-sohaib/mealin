package com.sarmad.mealin.foodlog

// Search: docs/decisions/2026-12-02-food-search-and-meal-rows.md
// Tests: docs/decisions/2026-11-27-test-strategy.md

import app.cash.sqldelight.db.SqlDriver
import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class SearchRankingTest {

    @Test
    fun bananaOnTheThreeFoodFixtureOrdersChipsThenMediumBananaThenSmoothie() = runTest {
        val catalogDriver = inMemorySqlDriver()
        val userDriver = inMemorySqlDriver()
        CatalogDatabase.Schema.create(catalogDriver)
        UserDatabase.Schema.create(userDriver)
        insertThreeFoodFixture(catalogDriver)
        val catalog = CatalogDatabase(catalogDriver)
        val store = FoodLogStore(
            search = SqlDelightFoodSearch(catalog),
            meals = SqlDelightMealLogRepository(
                catalog = catalog,
                user = UserDatabase(userDriver),
            ),
            clock = FixedClock(Instant.fromEpochMilliseconds(0L)),
        )

        store.apply(
            FoodLogIntent.Search(
                query = "banana",
                offset = 0,
                limit = 10,
            ),
        )

        // Rank 1 length 12, rank 1 length 32, rank 3 length 16.
        // Smoothie offset is 0 0 10 6, so the rank-1 offset rule does not apply.
        assertEquals(
            listOf(3L, 2L, 4L),
            store.state.value.results.map { hit -> hit.id },
        )
        assertEquals(
            listOf(
                "Banana chips",
                "Banana, Medium, 7\" - 7 7/8\" Long",
                "Smoothie, banana",
            ),
            store.state.value.results.map { hit -> hit.name },
        )
        catalogDriver.close()
        userDriver.close()
    }
}

fun assertBananaSearchReturnsFoodId2(driver: SqlDriver) {
    val hits = SqlDelightFoodSearch(CatalogDatabase(driver)).search(
        query = "banana",
        offset = 0,
        limit = 1_000,
    )

    assertTrue(hits.any { hit -> hit.id == 2L })
}
