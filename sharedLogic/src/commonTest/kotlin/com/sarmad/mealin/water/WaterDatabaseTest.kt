package com.sarmad.mealin.water

// User database: docs/decisions/2026-11-27-sqldelight-for-both-databases.md
// Log date: docs/decisions/2026-11-30-water-log-date-is-utc.md

import app.cash.sqldelight.db.SqlDriver
import com.sarmad.mealin.db.WaterDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.nutrition.formatDateToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class WaterDatabaseTest {

    @Test
    fun migrationFromVersion1SeedsNineContainersInIdOrder() {
        val driver = inMemorySqlDriver()
        WaterDatabase.Schema.create(driver)
        val rows = WaterDatabase(driver).waterContainerQueries.containersInIdOrder().executeAsList()

        assertEquals(
            listOf(
                SeededContainer(id = 1L, name = "Water Dispenser Cup", millilitres = 200.0),
                SeededContainer(id = 2L, name = "Small Glass", millilitres = 250.0),
                SeededContainer(id = 3L, name = "Tall Glass", millilitres = 300.0),
                SeededContainer(id = 4L, name = "Large Mug", millilitres = 350.0),
                SeededContainer(id = 5L, name = "Standard Water Bottle", millilitres = 450.0),
                SeededContainer(id = 6L, name = "Juice Bottle", millilitres = 500.0),
                SeededContainer(id = 7L, name = "Sports Bottle", millilitres = 600.0),
                SeededContainer(id = 8L, name = "Large Water Bottle", millilitres = 750.0),
                SeededContainer(id = 9L, name = "Travel Bottle", millilitres = 800.0),
            ),
            rows.map { row ->
                SeededContainer(
                    id = row.id,
                    name = row.name,
                    millilitres = row.containerSize,
                )
            },
        )
        driver.close()
    }

    @Test
    fun seededContainerSizeCanChange() {
        val driver = migratedUserDriver()
        driver.execute(
            identifier = null,
            sql = "UPDATE WaterContainer SET name = 'Edited Cup', containerSize = 210.0 WHERE id = 1",
            parameters = 0,
        )
        val first = WaterDatabase(driver).waterContainerQueries.containersInIdOrder().executeAsList().first()

        assertEquals("Edited Cup", first.name)
        assertEquals(210.0, first.containerSize)
        driver.close()
    }

    @Test
    fun driverLogsTheSelectedContainerOnTheUtcDate() = runTest {
        val driver = migratedUserDriver()
        val database = WaterDatabase(driver)
        val instant = Instant.parse("2026-11-29T23:30:00Z")
        val store = WaterStore(
            repository = SqlDelightWaterRepository(database),
            clock = DatabaseFixedClock(instant),
        )

        assertEquals(9, store.state.value.containers.size)
        store.apply(WaterIntent.SelectContainer(containerId = 2L))
        store.apply(WaterIntent.LogWater)

        val logged = database.waterLogQueries.loggedRows().executeAsOne()
        assertEquals(250, store.state.value.consumedMillilitres)
        assertEquals(0, store.state.value.goalMillilitres)
        assertEquals(instant.toEpochMilliseconds(), logged.createdAt)
        assertEquals(instant.toEpochMilliseconds(), logged.updatedAt)
        assertEquals(
            formatDateToInt(day = 29, month = 11, year = 2026).toLong(),
            logged.date,
        )
        driver.close()
    }

    @Test
    fun editContainerKeepsTheLoggedAmount() = runTest {
        val driver = migratedUserDriver()
        val database = WaterDatabase(driver)
        val instant = Instant.parse("2026-11-29T23:30:00Z")
        val store = WaterStore(
            repository = SqlDelightWaterRepository(database),
            clock = DatabaseFixedClock(instant),
        )

        store.apply(WaterIntent.LogWater)
        store.apply(
            WaterIntent.EditContainer(
                containerId = 9L,
                name = "Travel Bottle",
                millilitres = 810,
            ),
        )

        assertEquals(250, store.state.value.consumedMillilitres)
        val travel = database.waterContainerQueries.containersInIdOrder().executeAsList()
            .first { row -> row.id == 9L }
        assertEquals("Travel Bottle", travel.name)
        assertEquals(810.0, travel.containerSize)

        store.apply(
            WaterIntent.EditContainer(
                containerId = 9L,
                name = " ",
                millilitres = 900,
            ),
        )
        val still = database.waterContainerQueries.containersInIdOrder().executeAsList()
            .first { row -> row.id == 9L }
        assertEquals(810.0, still.containerSize)
        driver.close()
    }
}

private data class SeededContainer(
    val id: Long,
    val name: String,
    val millilitres: Double,
)

private fun migratedUserDriver(): SqlDriver {
    val driver = inMemorySqlDriver()
    WaterDatabase.Schema.create(driver)
    return driver
}

private class DatabaseFixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}
