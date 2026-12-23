package com.sarmad.mealin.foodlog

// Dispatcher: docs/decisions/2026-12-23-catalog-search-pages-the-match.md
// Injection: docs/decisions/2026-11-27-constructor-injection.md
// Tests: docs/decisions/2026-11-27-test-strategy.md

import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.test.runTest

class FoodLogStoreSearchDispatcherTest {

    @Test
    fun catalogSearchRunsOnThePassedIoDispatcher() = runTest {
        val catalogDriver = inMemorySqlDriver()
        val userDriver = inMemorySqlDriver()
        CatalogDatabase.Schema.create(catalogDriver)
        UserDatabase.Schema.create(userDriver)
        insertThreeFoodFixture(catalogDriver)
        val catalog = CatalogDatabase(catalogDriver)
        val io = FlagDispatcher()
        val store = FoodLogStore(
            search = SqlDelightFoodSearch(catalog),
            meals = SqlDelightMealLogRepository(
                catalog = catalog,
                user = UserDatabase(userDriver),
            ),
            clock = FixedClock(Instant.fromEpochMilliseconds(0L)),
            io = io,
        )

        store.apply(
            FoodLogIntent.Search(
                query = "banana",
                offset = 0,
                limit = 10,
            ),
        )

        assertTrue(io.used)
        assertEquals(
            listOf(3L, 2L, 4L),
            store.state.value.results.map { hit -> hit.id },
        )
        catalogDriver.close()
        userDriver.close()
    }
}

private class FlagDispatcher : CoroutineDispatcher() {
    var used = false

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        used = true
        block.run()
    }
}
