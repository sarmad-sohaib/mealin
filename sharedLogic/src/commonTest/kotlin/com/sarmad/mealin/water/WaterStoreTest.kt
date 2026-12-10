package com.sarmad.mealin.water

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class WaterStoreTest {

    @Test
    fun logIntentAddsTheSelectedContainerSize() = runTest {
        val repository = FakeWaterRepository(
            containers = listOf(
                WaterContainer(
                    id = 2L,
                    name = "Small Glass",
                    millilitres = 250,
                ),
                WaterContainer(
                    id = 9L,
                    name = "Travel Bottle",
                    millilitres = 800,
                ),
            ),
        )
        val store = WaterStore(
            repository = repository,
            clock = FixedClock(Instant.parse("2026-11-30T15:00:00Z")),
        )

        assertEquals(0, store.state.value.consumedMillilitres)
        assertEquals(0, store.state.value.goalMillilitres)
        assertEquals(2L, store.state.value.selectedContainerId)

        store.apply(WaterIntent.SelectContainer(containerId = 9L))
        store.apply(WaterIntent.LogWater)

        assertEquals(800, store.state.value.consumedMillilitres)
        assertEquals(0, store.state.value.goalMillilitres)
        assertEquals(0, store.state.value.remainingMillilitres)
    }

    @Test
    fun editKeepsTheLoggedAmountUntilThatContainerChanges() = runTest {
        val repository = FakeWaterRepository(
            containers = listOf(
                WaterContainer(
                    id = 2L,
                    name = "Small Glass",
                    millilitres = 250,
                ),
                WaterContainer(
                    id = 9L,
                    name = "Travel Bottle",
                    millilitres = 800,
                ),
            ),
        )
        val store = WaterStore(
            repository = repository,
            clock = FixedClock(Instant.parse("2026-11-30T15:00:00Z")),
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
        assertEquals(810, store.state.value.containers.first { container -> container.id == 9L }.millilitres)
        assertEquals("Travel Bottle", store.state.value.containers.first { container -> container.id == 9L }.name)

        store.apply(
            WaterIntent.EditContainer(
                containerId = 9L,
                name = " ",
                millilitres = 900,
            ),
        )
        store.apply(
            WaterIntent.EditContainer(
                containerId = 44L,
                name = "Missing",
                millilitres = 100,
            ),
        )
        store.apply(
            WaterIntent.EditContainer(
                containerId = 9L,
                name = "Travel Bottle",
                millilitres = 0,
            ),
        )

        assertEquals(810, store.state.value.containers.first { container -> container.id == 9L }.millilitres)
        assertEquals(2, store.state.value.containers.size)
        assertEquals(250, store.state.value.consumedMillilitres)
    }
}

private class FakeWaterRepository(
    containers: List<WaterContainer>,
) : WaterRepository {
    private val rows = containers.toMutableList()
    private val logs = mutableListOf<LoggedWater>()

    override fun containers(): List<WaterContainer> = rows.toList()

    override fun consumedMillilitres(date: Int): Int {
        return logs
            .filter { log -> log.date == date }
            .sumOf { log ->
                rows.first { container -> container.id == log.containerId }.millilitres
            }
    }

    override fun logWater(
        containerId: Long,
        date: Int,
        atEpochMillis: Long,
    ) {
        logs += LoggedWater(
            containerId = containerId,
            date = date,
        )
    }

    override fun updateContainer(
        containerId: Long,
        name: String,
        millilitres: Int,
        atEpochMillis: Long,
    ) {
        val index = rows.indexOfFirst { container -> container.id == containerId }
        if (index < 0) {
            return
        }
        rows[index] = rows[index].copy(
            name = name,
            millilitres = millilitres,
        )
    }

    override fun goalMillilitres(): Int = 0
}

private data class LoggedWater(
    val containerId: Long,
    val date: Int,
)

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}
