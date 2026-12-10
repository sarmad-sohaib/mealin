package com.sarmad.mealin.activitylog

// Activities: docs/decisions/2026-12-10-activities-show-the-stored-burn.md
// The burned integer is ActivityDayBurn. This test does not multiply a MET.

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class ActivityStoreTest {

    @Test
    fun loggingPublishesTheStoredBurnAndClearsTheSelection() = runTest {
        val repository = FakeActivityLogRepository()
        val store = ActivityStore(
            repository = repository,
            clock = FixedClock(Instant.parse("2026-11-30T15:00:00Z")),
        )

        assertEquals(0L, store.state.value.burned)
        assertEquals("Animal Care", store.state.value.choices.single().name)
        assertEquals(emptyList(), store.state.value.logged)

        store.apply(ActivityIntent.OpenActivity(activityId = 7L))
        assertEquals(7L, store.state.value.selectedActivityId)
        assertEquals("Animal Care", store.state.value.selectedName)
        assertEquals(4L, store.state.value.selectedLevelId)

        store.apply(ActivityIntent.SelectLevel(levelId = 3L))
        assertEquals(3L, store.state.value.selectedLevelId)

        store.apply(ActivityIntent.Log(minutes = 30))

        assertEquals(0L, store.state.value.selectedActivityId)
        assertEquals(11L, store.state.value.burned)
        assertEquals("Animal Care", store.state.value.logged.single().name)
        assertEquals(30L, store.state.value.logged.single().durationMinutes)
    }

    @Test
    fun aShortDurationAndAMissingActivityDoNotWrite() = runTest {
        val repository = FakeActivityLogRepository()
        val store = ActivityStore(
            repository = repository,
            clock = FixedClock(Instant.parse("2026-11-30T15:00:00Z")),
        )

        store.apply(ActivityIntent.Log(minutes = 30))
        store.apply(ActivityIntent.OpenActivity(activityId = 99L))
        store.apply(ActivityIntent.OpenActivity(activityId = 7L))
        store.apply(ActivityIntent.SelectLevel(levelId = 8L))
        store.apply(ActivityIntent.Log(minutes = 0))

        assertEquals(7L, store.state.value.selectedActivityId)
        assertEquals(4L, store.state.value.selectedLevelId)
        assertEquals(0L, store.state.value.burned)
        assertEquals(emptyList(), store.state.value.logged)

        store.apply(ActivityIntent.CloseActivity)
        assertEquals(0L, store.state.value.selectedActivityId)
        assertEquals(0L, store.state.value.burned)
    }
}

private class FakeActivityLogRepository : ActivityLogRepository {
    private var burned: Double = 0.0
    private var summary = DailyActivitySummary(
        logged = emptyList(),
        totalCaloriesBurned = 0L,
        totalWorkoutDuration = 0L,
    )

    override fun activities(): List<CatalogActivity> {
        return listOf(
            CatalogActivity(
                id = 7L,
                name = "Animal Care",
                categoryName = "cardio",
                defaultDurationMinutes = 30,
                equipmentNeeded = null,
                activityImpactLevel = null,
                indoor = null,
                outdoor = null,
                minimumDurationMinutes = 10,
                muscleGroupsTargeted = null,
                notes = null,
                image = null,
            ),
        )
    }

    override fun levels(activityId: Long): List<ActivityMetLevel> {
        if (activityId != 7L) {
            return emptyList()
        }
        return listOf(
            ActivityMetLevel(
                id = 3L,
                activityId = 7L,
                level = "low",
                description = null,
                mets = 2.5,
            ),
            ActivityMetLevel(
                id = 4L,
                activityId = 7L,
                level = "medium",
                description = null,
                mets = 4.5,
            ),
        )
    }

    override fun insert(
        activityId: Long,
        activityLevelId: Long,
        durationMinutes: Int,
        atEpochMillis: Long,
    ): Long {
        val name = if (activityId == 7L && activityLevelId == 3L) {
            "Animal Care"
        } else {
            "wrong"
        }
        burned = 10.6
        summary = DailyActivitySummary(
            logged = listOf(
                LoggedActivityTotal(
                    activityId = activityId,
                    activityName = name,
                    image = null,
                    totalDurationMinutes = durationMinutes.toLong(),
                    totalCaloriesBurned = 10L,
                    createdAt = atEpochMillis,
                ),
            ),
            totalCaloriesBurned = 10L,
            totalWorkoutDuration = durationMinutes.toLong(),
        )
        return 1L
    }

    override fun delete(
        activityId: Long,
        createdAt: Long,
    ) = Unit

    override fun burnedCalories(date: Int): Double = burned

    override fun dailySummary(date: Int): DailyActivitySummary = summary
}

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}
