package com.sarmad.mealin.activitylog

// Activity log rows: docs/decisions/2026-12-05-activity-log-rows-are-user-database-version-5.md
// Tests: docs/decisions/2026-11-27-test-strategy.md
// Burned calories: docs/decisions/2026-11-27-no-store-and-health-services.md

import app.cash.sqldelight.db.SqlDriver
import com.sarmad.mealin.activitycalories.ActivityWeightLog
import com.sarmad.mealin.activitycalories.activityCalories
import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.foodlog.insertThreeFoodFixture
import com.sarmad.mealin.foodlog.tableNames
import com.sarmad.mealin.nutrition.formatDateToInt
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class ActivityLogTest {

    @Test
    fun knownMetDurationAndWeightReturnsTheTask012Result() {
        val fixture = fixture(threeFoods = false)
        insertLevel(
            driver = fixture.catalogDriver,
            activityId = 1L,
            levelId = 1L,
            mets = 1.0,
        )
        insertWeight(
            user = fixture.user,
            weightLb = 100,
            atEpochMillis = loggedAt,
            date = loggedDate,
        )
        val id = fixture.repository.insert(
            activityId = 1L,
            activityLevelId = 1L,
            durationMinutes = 60,
            atEpochMillis = loggedAt,
        )
        val expected = activityCalories(
            mets = 1.0,
            durationMinutes = 60,
            activityAtMillis = loggedAt,
            weightLogs = listOf(
                ActivityWeightLog(
                    weightLb = 100,
                    createdAtMillis = loggedAt,
                ),
            ),
        )

        assertEquals(1L, id)
        assertEquals(expected, fixture.repository.burnedCalories(loggedDate))
        assertEquals(
            expected.roundToInt(),
            ActivityDayBurn(logs = fixture.repository).calories(loggedDate),
        )
        fixture.close()
    }

    @Test
    fun missingWeightUsesThe154PoundPath() {
        val fixture = fixture(threeFoods = false)
        insertLevel(
            driver = fixture.catalogDriver,
            activityId = 1L,
            levelId = 1L,
            mets = 1.0,
        )
        fixture.repository.insert(
            activityId = 1L,
            activityLevelId = 1L,
            durationMinutes = 60,
            atEpochMillis = loggedAt,
        )
        val expected = activityCalories(
            mets = 1.0,
            durationMinutes = 60,
            activityAtMillis = loggedAt,
            weightLogs = emptyList(),
        )

        assertEquals(expected, fixture.repository.burnedCalories(loggedDate))
        assertEquals(
            expected.roundToInt(),
            ActivityDayBurn(logs = fixture.repository).calories(loggedDate),
        )
        fixture.close()
    }

    @Test
    fun anotherUtcDayIsNotInTheTotal() {
        val fixture = fixture(threeFoods = false)
        insertLevel(
            driver = fixture.catalogDriver,
            activityId = 1L,
            levelId = 1L,
            mets = 1.0,
        )
        insertWeight(
            user = fixture.user,
            weightLb = 100,
            atEpochMillis = loggedAt,
            date = loggedDate,
        )
        fixture.repository.insert(
            activityId = 1L,
            activityLevelId = 1L,
            durationMinutes = 60,
            atEpochMillis = loggedAt,
        )

        assertEquals(0.0, fixture.repository.burnedCalories(nextDate))
        assertEquals(0, ActivityDayBurn(logs = fixture.repository).calories(nextDate))
        fixture.close()
    }

    @Test
    fun threeFoodFixtureHasNoActivitiesUntilThisTestInsertsOne() {
        val fixture = fixture(threeFoods = true)

        assertEquals(emptyList(), fixture.repository.activities().map { activity -> activity.name })

        insertActivity(
            driver = fixture.catalogDriver,
            id = 1L,
            name = "Bicycling",
            categoryId = 1L,
            categoryName = "cardio",
        )
        insertActivity(
            driver = fixture.catalogDriver,
            id = 2L,
            name = "Yoga",
            categoryId = 2L,
            categoryName = "flexibility",
        )
        insertLevel(
            driver = fixture.catalogDriver,
            activityId = 1L,
            levelId = 1L,
            level = "low",
            mets = 4.0,
        )
        insertLevel(
            driver = fixture.catalogDriver,
            activityId = 1L,
            levelId = 2L,
            level = "medium",
            mets = 8.0,
        )
        insertLevel(
            driver = fixture.catalogDriver,
            activityId = 2L,
            levelId = 3L,
            level = "low",
            mets = 3.5,
        )

        assertEquals(
            listOf("Bicycling", "Yoga"),
            fixture.repository.activities().map { activity -> activity.name },
        )
        assertEquals(
            listOf("cardio", "flexibility"),
            fixture.repository.activities().map { activity -> activity.categoryName },
        )
        assertEquals(
            setOf(4.0, 8.0),
            fixture.repository.levels(activityId = 1L).map { level -> level.mets }.toSet(),
        )
        assertEquals(
            listOf(3.5),
            fixture.repository.levels(activityId = 2L).map { level -> level.mets },
        )
        fixture.close()
    }

    @Test
    fun deleteRemovesTheExerciseLoggedOnThatUtcDay() {
        val fixture = fixture(threeFoods = false)
        insertLevel(
            driver = fixture.catalogDriver,
            activityId = 1L,
            levelId = 1L,
            mets = 1.0,
        )
        insertLevel(
            driver = fixture.catalogDriver,
            activityId = 2L,
            levelId = 2L,
            mets = 1.0,
        )
        insertWeight(
            user = fixture.user,
            weightLb = 100,
            atEpochMillis = loggedAt,
            date = loggedDate,
        )
        fixture.repository.insert(
            activityId = 1L,
            activityLevelId = 1L,
            durationMinutes = 60,
            atEpochMillis = loggedAt,
        )
        fixture.repository.insert(
            activityId = 2L,
            activityLevelId = 2L,
            durationMinutes = 60,
            atEpochMillis = laterSameDay,
        )
        fixture.repository.insert(
            activityId = 1L,
            activityLevelId = 1L,
            durationMinutes = 60,
            atEpochMillis = nextDay,
        )
        val weights = listOf(
            ActivityWeightLog(
                weightLb = 100,
                createdAtMillis = loggedAt,
            ),
        )
        val keptToday = activityCalories(
            mets = 1.0,
            durationMinutes = 60,
            activityAtMillis = laterSameDay,
            weightLogs = weights,
        )
        val keptTomorrow = activityCalories(
            mets = 1.0,
            durationMinutes = 60,
            activityAtMillis = nextDay,
            weightLogs = weights,
        )

        fixture.repository.delete(
            activityId = 1L,
            createdAt = laterSameDay,
        )

        assertEquals(keptToday, fixture.repository.burnedCalories(loggedDate))
        assertEquals(keptTomorrow, fixture.repository.burnedCalories(nextDate))
        fixture.close()
    }

    @Test
    fun dailySummarySumsDurationAndRoundedCaloriesForThatDay() {
        val fixture = fixture(threeFoods = false)
        insertLevel(
            driver = fixture.catalogDriver,
            activityId = 1L,
            levelId = 1L,
            mets = 1.0,
        )
        insertWeight(
            user = fixture.user,
            weightLb = 100,
            atEpochMillis = loggedAt,
            date = loggedDate,
        )
        val firstId = fixture.repository.insert(
            activityId = 1L,
            activityLevelId = 1L,
            durationMinutes = 60,
            atEpochMillis = loggedAt,
        )
        val secondId = fixture.repository.insert(
            activityId = 1L,
            activityLevelId = 1L,
            durationMinutes = 3,
            atEpochMillis = laterSameDay,
        )
        fixture.repository.insert(
            activityId = 1L,
            activityLevelId = 1L,
            durationMinutes = 45,
            atEpochMillis = nextDay,
        )
        val weights = listOf(
            ActivityWeightLog(
                weightLb = 100,
                createdAtMillis = loggedAt,
            ),
        )
        val first = activityCalories(
            mets = 1.0,
            durationMinutes = 60,
            activityAtMillis = loggedAt,
            weightLogs = weights,
        )
        val second = activityCalories(
            mets = 1.0,
            durationMinutes = 3,
            activityAtMillis = laterSameDay,
            weightLogs = weights,
        )

        val summary = fixture.repository.dailySummary(loggedDate)

        assertEquals(1L, firstId)
        assertEquals(2L, secondId)
        assertEquals(2, summary.logged.size)
        assertEquals(63L, summary.totalWorkoutDuration)
        assertEquals(
            (first.roundToInt() + second.roundToInt()).toLong(),
            summary.totalCaloriesBurned,
        )
        fixture.close()
    }

    @Test
    fun migrationFromTheWeightVersionCreatesActivityLog() {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 0,
            newVersion = 1,
        )
        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 1,
            newVersion = 2,
        )
        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 2,
            newVersion = 3,
        )
        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 3,
            newVersion = 4,
        )
        val before = tableNames(driver)
        assertTrue("activityLog" !in before)
        assertTrue("WeightLog" in before)

        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 4,
            newVersion = 5,
        )
        val after = tableNames(driver)

        assertTrue("activityLog" in after)
        // Forkue text ids: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
        assertEquals(8L, UserDatabase.Schema.version)
        driver.close()
    }
}

fun assertRealCatalogLists198Activities(driver: SqlDriver) {
    val userDriver = inMemorySqlDriver()
    try {
        UserDatabase.Schema.create(userDriver)
        val listed = SqlDelightActivityLogRepository(
            catalog = CatalogDatabase(driver),
            user = UserDatabase(userDriver),
        ).activities()
        assertEquals(198, listed.size)
    } finally {
        userDriver.close()
    }
}

private class Fixture(
    val catalogDriver: SqlDriver,
    val userDriver: SqlDriver,
    val user: UserDatabase,
    val repository: ActivityLogRepository,
) {
    fun close() {
        catalogDriver.close()
        userDriver.close()
    }
}

private fun fixture(threeFoods: Boolean): Fixture {
    val catalogDriver = inMemorySqlDriver()
    val userDriver = inMemorySqlDriver()
    CatalogDatabase.Schema.create(catalogDriver)
    UserDatabase.Schema.create(userDriver)
    if (threeFoods) {
        insertThreeFoodFixture(catalogDriver)
    }
    val user = UserDatabase(userDriver)
    return Fixture(
        catalogDriver = catalogDriver,
        userDriver = userDriver,
        user = user,
        repository = SqlDelightActivityLogRepository(
            catalog = CatalogDatabase(catalogDriver),
            user = user,
        ),
    )
}

private fun insertActivity(
    driver: SqlDriver,
    id: Long,
    name: String,
    categoryId: Long,
    categoryName: String,
) {
    driver.execute(
        identifier = null,
        sql = "INSERT INTO activityCategories(id, name) VALUES (?, ?)",
        parameters = 2,
        binders = {
            bindLong(0, categoryId)
            bindString(1, categoryName)
        },
    )
    driver.execute(
        identifier = null,
        sql = "INSERT INTO activities(id, activityName, categoryId) VALUES (?, ?, ?)",
        parameters = 3,
        binders = {
            bindLong(0, id)
            bindString(1, name)
            bindLong(2, categoryId)
        },
    )
}

private fun insertLevel(
    driver: SqlDriver,
    activityId: Long,
    levelId: Long,
    mets: Double,
    level: String = "medium",
) {
    driver.execute(
        identifier = null,
        sql = """
            INSERT INTO activities(id, activityName)
            VALUES (?, ?)
            ON CONFLICT(id) DO NOTHING
        """.trimIndent(),
        parameters = 2,
        binders = {
            bindLong(0, activityId)
            bindString(1, "Activity $activityId")
        },
    )
    driver.execute(
        identifier = null,
        sql = """
            INSERT INTO activityLevels(id, activityId, level, mets)
            VALUES (?, ?, ?, ?)
        """.trimIndent(),
        parameters = 4,
        binders = {
            bindLong(0, levelId)
            bindLong(1, activityId)
            bindString(2, level)
            bindDouble(3, mets)
        },
    )
}

private fun insertWeight(
    user: UserDatabase,
    weightLb: Int,
    atEpochMillis: Long,
    date: Int,
) {
    user.weightLogQueries.insertGoal(
        isCompleted = 0L,
        targetWeight = weightLb.toLong(),
        goal = "MaintainWeight",
        activityLevel = "low",
        calorieBudget = null,
        targetDate = date.toLong(),
        updatedAt = atEpochMillis,
        createdAt = atEpochMillis,
    )
    user.weightLogQueries.insertLog(
        goalId = 1L,
        weightLb = weightLb.toLong(),
        date = date.toLong(),
        updatedAt = atEpochMillis,
        createdAt = atEpochMillis,
    )
}

private val loggedAt = Instant.parse("2026-11-30T15:00:00Z").toEpochMilliseconds()

private val laterSameDay = Instant.parse("2026-11-30T16:00:00Z").toEpochMilliseconds()

private val nextDay = Instant.parse("2026-12-01T00:00:00Z").toEpochMilliseconds()

private val loggedDate = formatDateToInt(
    day = 30,
    month = 11,
    year = 2026,
)

private val nextDate = formatDateToInt(
    day = 1,
    month = 12,
    year = 2026,
)
