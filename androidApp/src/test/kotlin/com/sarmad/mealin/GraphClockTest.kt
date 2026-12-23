package com.sarmad.mealin

// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// A test passes one clock through the graph. Every store in that session sees it.

import com.sarmad.mealin.home.DayBudget
import com.sarmad.mealin.home.DayMeals
import com.sarmad.mealin.home.HomeDayStore
import com.sarmad.mealin.home.LoggedDay
import com.sarmad.mealin.home.ZeroDayBurn
import com.sarmad.mealin.nutrition.formatDateToInt
import com.sarmad.mealin.water.WaterContainer
import com.sarmad.mealin.water.WaterRepository
import com.sarmad.mealin.water.WaterStore
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.time.Clock
import kotlin.time.Instant

class GraphClockTest {

    @Test
    fun aFixedClockPassedThroughTheGraphIsTheClockStoresSee() {
        val instant = Instant.parse("2026-01-15T12:00:00Z")
        val clock = FixedClock(instant)
        val graph = AppGraph(clock = clock)
        val day = formatDateToInt(day = 15, month = 1, year = 2026)
        val water = RecordingWaterRepository()

        assertSame(clock, graph.shared.clock)
        assertEquals(instant, graph.shared.clock.now())

        val home = HomeDayStore(
            meals = EmptyDayMeals(),
            water = water,
            budget = EmptyDayBudget(),
            burn = ZeroDayBurn,
            clock = graph.shared.clock,
        )
        val waterStore = WaterStore(
            repository = water,
            clock = graph.shared.clock,
        )

        assertEquals(day, home.state.value.date)
        assertEquals(day, water.lastConsumedDate)
        assertEquals(0, waterStore.state.value.consumedMillilitres)
        assertEquals(emptyList(), productionScreensReadingTheSystemClock())
    }
}

private fun productionScreensReadingTheSystemClock(): List<String> {
    val root = repoRoot()
    val android = File(root, "androidApp/src/main/kotlin")
        .walkTopDown()
        .filter { file -> file.isFile && file.extension == "kt" }
        .filter { file -> file.name != "AppGraph.kt" }
        .flatMap { file ->
            clockReads(file.readText(), "Clock.System").map { line ->
                "${file.relativeTo(root).invariantSeparatorsPath}: $line"
            }
        }
    val ios = File(root, "iosApp/iosApp")
        .walkTopDown()
        .filter { file -> file.isFile && file.extension == "swift" }
        .filter { file -> file.name != "AppGraph.swift" }
        .flatMap { file ->
            clockReads(file.readText(), "systemClock()").map { line ->
                "${file.relativeTo(root).invariantSeparatorsPath}: $line"
            }
        }
    return (android + ios).sorted().toList()
}

private fun clockReads(source: String, needle: String): List<String> {
    return source.lineSequence()
        .map { line -> line.trim() }
        .filter { line -> needle in line && !line.startsWith("//") }
        .toList()
}

private fun repoRoot(): File {
    val userDir = System.getProperty("user.dir") ?: error("user.dir is not set")
    var dir = File(userDir).absoluteFile
    while (true) {
        if (File(dir, "settings.gradle.kts").isFile && File(dir, "sharedLogic").isDirectory) {
            return dir
        }
        dir = dir.parentFile ?: error("Repo root not found from $userDir")
    }
}

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}

private class EmptyDayMeals : DayMeals {
    override fun forDate(date: Int): LoggedDay {
        return LoggedDay(
            eaten = 0,
            breakfast = 0,
            lunch = 0,
            dinner = 0,
            snacks = 0,
        )
    }
}

private class EmptyDayBudget : DayBudget {
    override fun calorieBudget(date: Int): Int = 0

    override fun weightGoal() = null
}

private class RecordingWaterRepository : WaterRepository {
    var lastConsumedDate: Int? = null

    override fun containers(): List<WaterContainer> = emptyList()

    override fun consumedMillilitres(date: Int): Int {
        lastConsumedDate = date
        return 0
    }

    override fun logWater(
        containerId: Long,
        date: Int,
        atEpochMillis: Long,
    ) = Unit

    override fun goalMillilitres(): Int = 0
}
