package com.sarmad.mealin.activitycalories

// Business rules: docs/decisions/2026-11-27-test-strategy.md
// Day boundary: date(createdAt / 1000, 'unixepoch')

import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityCaloriesTest {

    @Test
    fun sameUtcDayWeightIncludesALaterClockTimeOnThatDay() {
        val activityAtMillis = 86_400_000L
        assertEquals(
            1.0 * (180 * 0.45359237) * (60 / 60.0),
            activityCalories(
                mets = 1.0,
                durationMinutes = 60,
                activityAtMillis = activityAtMillis,
                weightLogs = listOf(
                    ActivityWeightLog(weightLb = 140, createdAtMillis = 86_399_999L),
                    ActivityWeightLog(weightLb = 180, createdAtMillis = 172_799_999L),
                ),
            ),
        )
    }

    @Test
    fun earlierUtcDayWeightIsTheLatestPositiveOnOrBeforeTheActivityDay() {
        val activityAtMillis = 172_800_000L
        assertEquals(
            1.0 * (165 * 0.45359237) * (60 / 60.0),
            activityCalories(
                mets = 1.0,
                durationMinutes = 60,
                activityAtMillis = activityAtMillis,
                weightLogs = listOf(
                    ActivityWeightLog(weightLb = 150, createdAtMillis = 0L),
                    ActivityWeightLog(weightLb = 165, createdAtMillis = 86_400_000L),
                ),
            ),
        )
    }

    @Test
    fun laterUtcDayWeightIsIgnoredWhenAnEarlierPositiveWeightExists() {
        val activityAtMillis = 86_399_999L
        assertEquals(
            1.0 * (170 * 0.45359237) * (60 / 60.0),
            activityCalories(
                mets = 1.0,
                durationMinutes = 60,
                activityAtMillis = activityAtMillis,
                weightLogs = listOf(
                    ActivityWeightLog(weightLb = 170, createdAtMillis = 1_000L),
                    ActivityWeightLog(weightLb = 220, createdAtMillis = 86_400_000L),
                ),
            ),
        )
    }

    @Test
    fun zeroWeightIsIgnored() {
        val activityAtMillis = 86_400_000L
        assertEquals(
            1.0 * (165 * 0.45359237) * (60 / 60.0),
            activityCalories(
                mets = 1.0,
                durationMinutes = 60,
                activityAtMillis = activityAtMillis,
                weightLogs = listOf(
                    ActivityWeightLog(weightLb = 165, createdAtMillis = 0L),
                    ActivityWeightLog(weightLb = 0, createdAtMillis = 172_799_999L),
                ),
            ),
        )
    }

    @Test
    fun missingPositiveWeightUsesOneHundredFiftyFourPounds() {
        val expected = 1.0 * (154 * 0.45359237) * (60 / 60.0)
        assertEquals(
            expected,
            activityCalories(
                mets = 1.0,
                durationMinutes = 60,
                activityAtMillis = 0L,
                weightLogs = emptyList(),
            ),
        )
        assertEquals(
            expected,
            activityCalories(
                mets = 1.0,
                durationMinutes = 60,
                activityAtMillis = 0L,
                weightLogs = listOf(
                    ActivityWeightLog(weightLb = 0, createdAtMillis = 0L),
                ),
            ),
        )
    }

    @Test
    fun oneMetForSixtyMinutesAtOneHundredPoundsIs100Times045359237() {
        // 1 * (100 * 0.45359237) * (60 / 60.0) = 45.359237
        assertEquals(
            45.359237,
            activityCalories(
                mets = 1.0,
                durationMinutes = 60,
                activityAtMillis = 0L,
                weightLogs = listOf(
                    ActivityWeightLog(weightLb = 100, createdAtMillis = 0L),
                ),
            ),
        )
    }

    @Test
    fun laterUtcDayWeightIsUsedWhenNoEarlierPositiveWeightExists() {
        val activityAtMillis = 86_399_999L
        assertEquals(
            1.0 * (190 * 0.45359237) * (60 / 60.0),
            activityCalories(
                mets = 1.0,
                durationMinutes = 60,
                activityAtMillis = activityAtMillis,
                weightLogs = listOf(
                    ActivityWeightLog(weightLb = 0, createdAtMillis = 1_000L),
                    ActivityWeightLog(weightLb = 190, createdAtMillis = 86_400_000L),
                ),
            ),
        )
    }
}
