package com.sarmad.mealin.weight

// Outcomes: docs/tasks/024-weight-and-weigh-in.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Weight rows: docs/decisions/2026-12-05-weight-rows-are-user-database-version-4.md
// BMI: docs/decisions/2026-11-27-test-strategy.md

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.nutrition.calculateBMIFromCmAndLbs
import com.sarmad.mealin.nutrition.formatDateToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class WeighInTest {

    @Test
    fun updatePathFailsWhenThereIsNoTimestamp() = runTest {
        val store = weighInStore(
            mostRecentTimestamp = null,
            updateCount = 1,
            insertCount = 1,
            dayId = null,
        )

        store.apply(
            WeightIntent.WeighIn(
                weightLb = 75,
                goalId = null,
                updateCurrent = true,
            ),
        )

        assertEquals(WeighInResult.Failure, store.state.value.result)
    }

    @Test
    fun updatePathFailsWhenTheWriteCountIsZero() = runTest {
        val store = weighInStore(
            mostRecentTimestamp = 1000L,
            updateCount = 0,
            insertCount = 1,
            dayId = null,
        )

        store.apply(
            WeightIntent.WeighIn(
                weightLb = 75,
                goalId = null,
                updateCurrent = true,
            ),
        )

        assertEquals(WeighInResult.Failure, store.state.value.result)
    }

    @Test
    fun updatePathSucceedsWhenTheWriteCountIsPositive() = runTest {
        val store = weighInStore(
            mostRecentTimestamp = 1000L,
            updateCount = 1,
            insertCount = 0,
            dayId = null,
        )

        store.apply(
            WeightIntent.WeighIn(
                weightLb = 75,
                goalId = null,
                updateCurrent = true,
            ),
        )

        assertEquals(WeighInResult.Success, store.state.value.result)
    }

    @Test
    fun newWeighInFailsWhenTheInsertCountIsZero() = runTest {
        val store = weighInStore(
            mostRecentTimestamp = null,
            updateCount = 1,
            insertCount = 0,
            dayId = null,
        )

        store.apply(
            WeightIntent.WeighIn(
                weightLb = 75,
                goalId = null,
                updateCurrent = false,
            ),
        )

        assertEquals(WeighInResult.Failure, store.state.value.result)
    }

    @Test
    fun newWeighInSucceedsWhenTheInsertCountIsPositive() = runTest {
        val store = weighInStore(
            mostRecentTimestamp = null,
            updateCount = 0,
            insertCount = 1,
            dayId = null,
        )

        store.apply(
            WeightIntent.WeighIn(
                weightLb = 75,
                goalId = null,
                updateCurrent = false,
            ),
        )

        assertEquals(WeighInResult.Success, store.state.value.result)
    }

    @Test
    fun sameDayWeighInFailsWhenTheUpdateCountIsZero() = runTest {
        val store = weighInStore(
            mostRecentTimestamp = null,
            updateCount = 0,
            insertCount = 1,
            dayId = 5L,
        )

        store.apply(
            WeightIntent.WeighIn(
                weightLb = 75,
                goalId = null,
                updateCurrent = false,
            ),
        )

        assertEquals(WeighInResult.Failure, store.state.value.result)
    }

    @Test
    fun sameDayWeighInSucceedsWhenTheUpdateCountIsPositive() = runTest {
        val store = weighInStore(
            mostRecentTimestamp = null,
            updateCount = 1,
            insertCount = 0,
            dayId = 5L,
        )

        store.apply(
            WeightIntent.WeighIn(
                weightLb = 75,
                goalId = null,
                updateCurrent = false,
            ),
        )

        assertEquals(WeighInResult.Success, store.state.value.result)
    }

    @Test
    fun goalIdOnTheLogIsTheOneTheCallerPassed() = runTest {
        val store = weighInStore(
            mostRecentTimestamp = null,
            updateCount = 1,
            insertCount = 0,
            dayId = 5L,
            currentGoalId = 42L,
        )

        store.apply(
            WeightIntent.WeighIn(
                weightLb = 75,
                goalId = 99L,
                updateCurrent = false,
            ),
        )

        assertEquals(WeighInResult.Success, store.state.value.result)
        assertEquals(99L, store.state.value.loggedGoalId)
    }

    @Test
    fun storedLogKeepsTheCallerGoalIdAndTheClock() = runTest {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val database = UserDatabase(driver)
        insertGoal(
            database = database,
            goal = "LooseWeight",
            calorieBudget = 1000L,
            targetWeight = 200L,
            activityLevel = "MOSTLY_SEATED",
        )
        insertGoal(
            database = database,
            goal = "GainWeight",
            calorieBudget = 1000L,
            targetWeight = 200L,
            activityLevel = "MOSTLY_SEATED",
        )
        val repository = SqlDelightWeightRepository(database)
        val inserted = WeightStore(
            repository = repository,
            clock = FixedClock(dayStart),
        )

        inserted.apply(
            WeightIntent.WeighIn(
                weightLb = 70,
                goalId = 2L,
                updateCurrent = false,
            ),
        )

        assertEquals(WeighInResult.Success, inserted.state.value.result)
        assertEquals(2L, inserted.state.value.loggedGoalId)

        val updated = WeightStore(
            repository = repository,
            clock = FixedClock(weighInInstant),
        )
        updated.apply(
            WeightIntent.WeighIn(
                weightLb = 75,
                goalId = 1L,
                updateCurrent = false,
            ),
        )

        assertEquals(WeighInResult.Success, updated.state.value.result)
        assertEquals(1L, updated.state.value.loggedGoalId)
        assertEquals(weighInInstant.toEpochMilliseconds(), updated.state.value.loggedAtEpochMillis)
        val logs = logRows(driver)
        assertEquals(1, logs.size)
        assertEquals(1L, logs[0].goalId)
        assertEquals(75L, logs[0].weight)
        assertEquals(weighInDate.toLong(), logs[0].date)
        assertEquals(weighInInstant.toEpochMilliseconds(), logs[0].updatedAt)
        assertEquals(dayStart.toEpochMilliseconds(), logs[0].createdAt)
        driver.close()
    }

    @Test
    fun bmiUsesCentimetresAndPoundsThroughTheNutritionFunction() = runTest {
        val heightCm = 175
        val weightLb = 154
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val database = UserDatabase(driver)
        database.userProfileQueries.insertProfile(
            heightCm = heightCm.toLong(),
            ageYears = 30L,
            gender = "MALE",
            activityLevel = "MOSTLY_SEATED",
        )
        insertGoal(
            database = database,
            goal = "LooseWeight",
            calorieBudget = 1000L,
            targetWeight = 200L,
            activityLevel = "MOSTLY_SEATED",
        )
        database.weightLogQueries.insertLog(
            goalId = 1L,
            weightLb = weightLb.toLong(),
            date = 0L,
            updatedAt = 0L,
            createdAt = 0L,
        )
        val store = WeightStore(
            repository = SqlDelightWeightRepository(database),
            clock = FixedClock(weighInInstant),
        )

        assertEquals(
            (heightCm to weightLb).calculateBMIFromCmAndLbs(),
            store.state.value.bmi,
        )
        driver.close()
    }

    @Test
    fun completingTheGoalMarksItCompleted() = runTest {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val database = UserDatabase(driver)
        insertGoal(
            database = database,
            goal = "LooseWeight",
            calorieBudget = 1000L,
            targetWeight = 200L,
            activityLevel = "MOSTLY_SEATED",
        )
        val store = WeightStore(
            repository = SqlDelightWeightRepository(database),
            clock = FixedClock(weighInInstant),
        )

        assertEquals(false, store.state.value.goalCompleted)
        assertEquals("LooseWeight", store.state.value.goal)

        store.apply(WeightIntent.CompleteGoal)

        assertEquals(true, store.state.value.goalCompleted)
        assertEquals("LooseWeight", store.state.value.goal)
        val goals = goalRows(driver)
        assertEquals(1, goals.size)
        assertEquals(1L, goals[0].completed)
        driver.close()
    }

    @Test
    fun switchingToMaintainStoresTheSavedBudget() = runTest {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val database = UserDatabase(driver)
        database.userPreferenceQueries.insertPreference(
            weightUnit = "lb",
            waterUnit = "ml",
            heightUnit = "cm",
            languageCode = "en",
            calorieBudget = 1800L,
            waterTargetMillilitres = 2450L,
            targetWeightLb = 154L,
        )
        insertGoal(
            database = database,
            goal = "LooseWeight",
            calorieBudget = 1000L,
            targetWeight = 200L,
            activityLevel = "MOSTLY_SEATED",
        )
        database.weightLogQueries.insertLog(
            goalId = 1L,
            weightLb = 154L,
            date = 0L,
            updatedAt = 0L,
            createdAt = 0L,
        )
        val store = WeightStore(
            repository = SqlDelightWeightRepository(database),
            clock = FixedClock(weighInInstant),
        )

        assertEquals("LooseWeight", store.state.value.goal)
        assertEquals(1000, store.state.value.calorieBudget)
        assertEquals(200, store.state.value.targetWeightLb)
        assertEquals(false, store.state.value.goalCompleted)

        store.apply(WeightIntent.SwitchToMaintain)

        assertEquals("MaintainWeight", store.state.value.goal)
        assertEquals(1800, store.state.value.calorieBudget)
        assertEquals(154, store.state.value.targetWeightLb)
        assertEquals(false, store.state.value.goalCompleted)
        val goals = goalRows(driver)
        assertEquals(2, goals.size)
        assertEquals("LooseWeight", goals[0].goal)
        assertEquals(0L, goals[0].completed)
        assertEquals(1000L, goals[0].calorieBudget)
        assertEquals("MaintainWeight", goals[1].goal)
        assertEquals(0L, goals[1].completed)
        assertEquals(1800L, goals[1].calorieBudget)
        assertEquals(154L, goals[1].targetWeight)
        assertEquals("MOSTLY_SEATED", goals[1].activityLevel)
        assertEquals(weighInDate.toLong(), goals[1].targetDate)
        assertEquals(weighInInstant.toEpochMilliseconds(), goals[1].updatedAt)
        assertEquals(weighInInstant.toEpochMilliseconds(), goals[1].createdAt)
        driver.close()
    }

    @Test
    fun loggedWeightAndTheReplacementGoalStay() = runTest {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val database = UserDatabase(driver)
        database.userPreferenceQueries.insertPreference(
            weightUnit = "lb",
            waterUnit = "ml",
            heightUnit = "cm",
            languageCode = "en",
            calorieBudget = 1800L,
            waterTargetMillilitres = 2000L,
            targetWeightLb = 0L,
        )
        insertGoal(
            database = database,
            goal = "LooseWeight",
            calorieBudget = 1800L,
            targetWeight = 0L,
            activityLevel = "MOSTLY_SEATED",
        )
        val store = WeightStore(
            repository = SqlDelightWeightRepository(database),
            clock = FixedClock(weighInInstant),
        )

        assertEquals(0, store.state.value.currentWeightLb)
        store.apply(
            WeightIntent.WeighIn(
                weightLb = 180,
                goalId = null,
                updateCurrent = false,
            ),
        )
        assertEquals(WeighInResult.Success, store.state.value.result)
        assertEquals(180, store.state.value.currentWeightLb)

        store.apply(
            WeightIntent.SetGoal(
                goal = " ",
                targetWeightLb = 170,
                calorieBudget = 1900,
            ),
        )
        assertEquals(1, goalRows(driver).size)
        assertEquals(0, store.state.value.targetWeightLb)

        store.apply(
            WeightIntent.SetGoal(
                goal = "LooseWeight",
                targetWeightLb = 170,
                calorieBudget = 1900,
            ),
        )
        assertEquals(180, store.state.value.currentWeightLb)
        assertEquals("LooseWeight", store.state.value.goal)
        assertEquals(170, store.state.value.targetWeightLb)
        assertEquals(1900, store.state.value.calorieBudget)
        val goals = goalRows(driver)
        assertEquals(2, goals.size)
        assertEquals("LooseWeight", goals[1].goal)
        assertEquals(170L, goals[1].targetWeight)
        assertEquals(1900L, goals[1].calorieBudget)
        assertEquals("MOSTLY_SEATED", goals[1].activityLevel)
        assertEquals(
            170,
            database.userPreferenceQueries.preference().executeAsOne().targetWeightLb.toInt(),
        )
        assertEquals(180, database.weightLogQueries.currentWeightLb().executeAsOne().toInt())
        driver.close()
    }

    @Test
    fun migrationFromTheMealVersionCreatesWeightTables() {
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
        val before = tableNames(driver)
        assertTrue("WeightLog" !in before)
        assertTrue("WeightGoal" !in before)

        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 3,
            newVersion = 4,
        )
        val after = tableNames(driver)

        assertTrue("WeightLog" in after)
        assertTrue("WeightGoal" in after)
        // Forkue text ids: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
        assertEquals(8L, UserDatabase.Schema.version)
        driver.close()
    }
}

private val dayStart = Instant.parse("2026-11-30T00:00:00Z")

private val weighInInstant = Instant.parse("2026-11-30T15:00:00Z")

private val weighInDate = formatDateToInt(
    day = 30,
    month = 11,
    year = 2026,
)

private fun weighInStore(
    mostRecentTimestamp: Long?,
    updateCount: Long,
    insertCount: Long,
    dayId: Long?,
    currentGoalId: Long = 42L,
): WeightStore {
    return WeightStore(
        repository = FakeWeightRepository(
            mostRecentTimestamp = mostRecentTimestamp,
            updateCount = updateCount,
            insertCount = insertCount,
            dayId = dayId,
            currentGoalId = currentGoalId,
        ),
        clock = FixedClock(weighInInstant),
    )
}

private fun insertGoal(
    database: UserDatabase,
    goal: String,
    calorieBudget: Long,
    targetWeight: Long,
    activityLevel: String,
) {
    database.weightLogQueries.insertGoal(
        isCompleted = 0L,
        targetWeight = targetWeight,
        goal = goal,
        activityLevel = activityLevel,
        calorieBudget = calorieBudget,
        targetDate = null,
        updatedAt = 0L,
        createdAt = 0L,
    )
}

private class FakeWeightRepository(
    private val mostRecentTimestamp: Long?,
    private val updateCount: Long,
    private val insertCount: Long,
    private val dayId: Long?,
    private val currentGoalId: Long,
) : WeightRepository {
    private var writtenGoalId: Long? = null

    override fun mostRecentTimestamp(): Long? = mostRecentTimestamp

    override fun dayId(atEpochMillis: Long): Long? = dayId

    override fun updateWeight(
        goalId: Long,
        weightLb: Int,
        atEpochMillis: Long,
    ): Long {
        if (updateCount > 0L) {
            writtenGoalId = goalId
        }
        return updateCount
    }

    override fun insertWeight(
        goalId: Long,
        weightLb: Int,
        atEpochMillis: Long,
        date: Int,
    ): Long {
        if (insertCount > 0L) {
            writtenGoalId = goalId
        }
        return insertCount
    }

    override fun currentGoalId(): Long = currentGoalId

    override fun goalIdOnLatestLog(): Long? = writtenGoalId

    override fun completeGoal(goalId: Long) = Unit

    override fun switchToMaintain(
        targetDate: Int,
        atEpochMillis: Long,
    ) = Unit

    override fun heightCm(): Int? = null

    override fun currentWeightLb(): Int? = null

    override fun latestGoal(): WeightGoal? = null

    override fun replaceGoal(
        goal: String,
        targetWeightLb: Int,
        calorieBudget: Int,
        atEpochMillis: Long,
    ): Long = 0L
}

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}

private data class GoalRow(
    val completed: Long,
    val targetWeight: Long,
    val goal: String?,
    val activityLevel: String?,
    val calorieBudget: Long?,
    val targetDate: Long?,
    val updatedAt: Long,
    val createdAt: Long,
)

private data class LogRow(
    val goalId: Long,
    val weight: Long,
    val date: Long,
    val updatedAt: Long,
    val createdAt: Long,
)

private fun goalRows(driver: SqlDriver): List<GoalRow> {
    return driver.executeQuery(
        identifier = null,
        sql = """
            SELECT
              isCompleted,
              targetWeight,
              goal,
              activityLevel,
              calorieBudget,
              targetDate,
              updatedAt,
              createdAt
            FROM WeightGoal
            ORDER BY id
        """.trimIndent(),
        mapper = { cursor ->
            val rows = mutableListOf<GoalRow>()
            while (cursor.next().value) {
                rows += GoalRow(
                    completed = cursor.getLong(0) ?: 0L,
                    targetWeight = cursor.getLong(1) ?: 0L,
                    goal = cursor.getString(2),
                    activityLevel = cursor.getString(3),
                    calorieBudget = cursor.getLong(4),
                    targetDate = cursor.getLong(5),
                    updatedAt = cursor.getLong(6) ?: 0L,
                    createdAt = cursor.getLong(7) ?: 0L,
                )
            }
            QueryResult.Value(rows)
        },
        parameters = 0,
    ).value
}

private fun logRows(driver: SqlDriver): List<LogRow> {
    return driver.executeQuery(
        identifier = null,
        sql = """
            SELECT weightGoalId, weight, date, updatedAt, createdAt
            FROM WeightLog
            ORDER BY id
        """.trimIndent(),
        mapper = { cursor ->
            val rows = mutableListOf<LogRow>()
            while (cursor.next().value) {
                rows += LogRow(
                    goalId = cursor.getLong(0) ?: 0L,
                    weight = cursor.getLong(1) ?: 0L,
                    date = cursor.getLong(2) ?: 0L,
                    updatedAt = cursor.getLong(3) ?: 0L,
                    createdAt = cursor.getLong(4) ?: 0L,
                )
            }
            QueryResult.Value(rows)
        },
        parameters = 0,
    ).value
}

private fun tableNames(driver: SqlDriver): Set<String> {
    return driver.executeQuery(
        identifier = null,
        sql = "SELECT name FROM sqlite_master WHERE type = 'table'",
        mapper = { cursor ->
            val names = mutableListOf<String>()
            while (cursor.next().value) {
                val name = cursor.getString(0)
                if (name != null) {
                    names += name
                }
            }
            QueryResult.Value(names)
        },
        parameters = 0,
    ).value.toSet()
}
