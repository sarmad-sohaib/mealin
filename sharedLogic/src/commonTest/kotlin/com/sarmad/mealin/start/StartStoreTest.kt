package com.sarmad.mealin.start

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md
// The guest budget is the number passed to insertGuest. This test does not calculate it.

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.onboarding.OnboardingRepository
import com.sarmad.mealin.onboarding.SavedProfile
import com.sarmad.mealin.onboarding.SqlDelightOnboardingRepository
import com.sarmad.mealin.seam.AppLocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class StartStoreTest {

    @Test
    fun newInstallMovesFromSplashToIntroThenPartOne() = runTest {
        val store = memoryStore()

        assertEquals(StartStep.Splash, store.state.value.step)
        assertEquals(guestLowCalories, store.state.value.calorieTarget)
        assertEquals(GuestCalorieBand.Losing, store.state.value.band)
        assertEquals(GuestPreset.Low, store.state.value.preset)

        store.apply(StartIntent.StartNow)
        assertEquals(StartStep.Splash, store.state.value.step)

        store.apply(StartIntent.ContinueFromSplash)
        assertEquals(StartStep.Intro, store.state.value.step)

        store.apply(StartIntent.StartNow)
        assertEquals(StartStep.PartOne, store.state.value.step)
        assertEquals(false, store.state.value.saved)
    }

    @Test
    fun guestPresetsBandsAndClampStayOnTheCaloSyncRange() = runTest {
        val store = memoryStore()
        store.apply(StartIntent.ContinueFromSplash)
        store.apply(StartIntent.ContinueAsGuest)

        assertEquals(guestLowCalories, store.state.value.calorieTarget)
        assertEquals(GuestCalorieBand.Losing, store.state.value.band)
        assertEquals(GuestPreset.Low, store.state.value.preset)

        store.apply(StartIntent.AdjustCalories(delta = 50))
        assertEquals(guestLowCalories, store.state.value.calorieTarget)

        repeat(3) {
            store.apply(StartIntent.AdjustCalories(delta = 100))
        }
        assertEquals(2100, store.state.value.calorieTarget)
        assertEquals(GuestCalorieBand.Losing, store.state.value.band)
        assertNull(store.state.value.preset)

        store.apply(StartIntent.AdjustCalories(delta = 100))
        assertEquals(guestMediumCalories, store.state.value.calorieTarget)
        assertEquals(GuestCalorieBand.Maintaining, store.state.value.band)
        assertEquals(GuestPreset.Medium, store.state.value.preset)

        store.apply(StartIntent.SelectPreset(preset = GuestPreset.High))
        assertEquals(guestHighCalories, store.state.value.calorieTarget)
        assertEquals(GuestCalorieBand.Gaining, store.state.value.band)
        assertEquals(GuestPreset.High, store.state.value.preset)

        store.apply(StartIntent.AdjustCalories(delta = -100))
        assertEquals(2300, store.state.value.calorieTarget)
        assertEquals(GuestCalorieBand.Maintaining, store.state.value.band)
        assertEquals(GuestPreset.Medium, store.state.value.preset)

        assertEquals(GuestCalorieBand.Losing, guestBand(2199))
        assertEquals(GuestCalorieBand.Maintaining, guestBand(2200))
        assertEquals(GuestCalorieBand.Maintaining, guestBand(2399))
        assertEquals(GuestCalorieBand.Gaining, guestBand(2400))
        assertEquals(GuestPreset.Low, guestPreset(guestMinimumCalories))
        assertNull(guestPreset(1900))
        assertEquals(GuestPreset.High, guestPreset(guestMaximumCalories))

        store.apply(StartIntent.SelectPreset(preset = GuestPreset.Low))
        val stepsToFloor = (guestLowCalories - guestMinimumCalories) / 100
        repeat(stepsToFloor + 1) {
            store.apply(StartIntent.AdjustCalories(delta = -100))
        }
        assertEquals(guestMinimumCalories, store.state.value.calorieTarget)
        store.apply(StartIntent.AdjustCalories(delta = -100))
        assertEquals(guestMinimumCalories, store.state.value.calorieTarget)

        val stepsToCeiling = (guestMaximumCalories - guestMinimumCalories) / 100
        repeat(stepsToCeiling + 1) {
            store.apply(StartIntent.AdjustCalories(delta = 100))
        }
        assertEquals(guestMaximumCalories, store.state.value.calorieTarget)
        store.apply(StartIntent.AdjustCalories(delta = 100))
        assertEquals(guestMaximumCalories, store.state.value.calorieTarget)
        assertEquals(GuestPreset.High, store.state.value.preset)
    }

    @Test
    fun confirmGuestWritesTheChosenBudgetAndReturnOpensToday() = runTest {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val database = UserDatabase(driver)
        val repository = SqlDelightOnboardingRepository(database)
        val writer = SqlDelightGuestCalorieWriter(database)
        val clock = FixedClock(Instant.parse("2026-12-07T00:00:00Z"))
        val store = store(
            repository = repository,
            guest = writer,
            clock = clock,
        )

        store.apply(StartIntent.ContinueFromSplash)
        store.apply(StartIntent.ContinueAsGuest)
        store.apply(StartIntent.SelectPreset(preset = GuestPreset.High))
        store.apply(StartIntent.AdjustCalories(delta = -100))
        store.apply(StartIntent.ConfirmGuest)

        val saved = repository.profile()
        assertEquals(2300, saved?.calorieBudget)
        assertEquals(0, saved?.heightCm)
        assertEquals(0, saved?.ageYears)
        assertEquals("MALE", saved?.gender)
        assertEquals("", saved?.activityLevel)
        assertEquals("lb", saved?.weightUnit)
        assertEquals("ml", saved?.waterUnit)
        assertEquals("cm", saved?.heightUnit)
        assertEquals("en", saved?.languageCode)
        assertEquals(2000, saved?.waterTargetMillilitres)
        assertEquals(0, saved?.targetWeightLb)
        assertEquals(0L, longQuery(driver, "SELECT COUNT(*) FROM WeightLog"))
        assertEquals(0L, longQuery(driver, "SELECT targetWeight FROM WeightGoal"))
        assertEquals(2300L, longQuery(driver, "SELECT calorieBudget FROM WeightGoal"))
        assertNull(stringQuery(driver, "SELECT goal FROM WeightGoal"))
        assertEquals(1L, longQuery(driver, "SELECT COUNT(*) FROM UserProfile"))
        assertEquals(clock.now().toEpochMilliseconds(), longQuery(driver, "SELECT createdAt FROM WeightGoal"))

        assertEquals(StartStep.Today, store.state.value.step)
        assertEquals(2300, store.state.value.calorieTarget)
        assertTrue(store.state.value.saved)

        store.apply(StartIntent.ConfirmGuest)
        assertEquals(1L, longQuery(driver, "SELECT COUNT(*) FROM UserProfile"))

        val returned = store(
            repository = repository,
            guest = writer,
            clock = clock,
        )
        assertEquals(StartStep.Today, returned.state.value.step)
        assertEquals(2300, returned.state.value.calorieTarget)
        assertTrue(returned.state.value.saved)

        driver.close()
    }

    @Test
    fun openSavedReadsTheProfileBudget() = runTest {
        val profiles = MemoryProfiles()
        val store = store(
            repository = profiles,
            guest = MemoryGuest(),
            clock = FixedClock(Instant.parse("2026-12-07T00:00:00Z")),
        )
        store.apply(StartIntent.ContinueFromSplash)
        store.apply(StartIntent.StartNow)
        store.apply(StartIntent.OpenSaved)
        assertEquals(StartStep.PartOne, store.state.value.step)

        profiles.insertProfile(
            profile = SavedProfile(
                id = 1L,
                heightCm = 175,
                ageYears = 26,
                gender = "MALE",
                activityLevel = "MODERATE_ACTIVE",
                weightUnit = "lb",
                waterUnit = "ml",
                heightUnit = "cm",
                languageCode = "en",
                calorieBudget = 1764,
                waterTargetMillilitres = 3276,
                targetWeightLb = 146,
            ),
        )
        store.apply(StartIntent.OpenSaved)
        assertEquals(StartStep.Today, store.state.value.step)
        assertEquals(1764, store.state.value.calorieTarget)
        assertEquals(true, store.state.value.saved)
    }
}

private fun memoryStore(): StartStore {
    return store(
        repository = MemoryProfiles(),
        guest = MemoryGuest(),
        clock = FixedClock(Instant.parse("2026-12-07T00:00:00Z")),
    )
}

private fun store(
    repository: OnboardingRepository,
    guest: GuestCalorieWriter,
    clock: Clock,
    io: CoroutineDispatcher = Dispatchers.Unconfined,
): StartStore {
    return StartStore(
        repository = repository,
        guest = guest,
        locale = AppLocale(languageTag = "en"),
        clock = clock,
        io = io,
    )
}

private class MemoryProfiles : OnboardingRepository {
    private var saved: SavedProfile? = null

    override fun profile(): SavedProfile? = saved

    override fun insertProfile(profile: SavedProfile?) {
        if (profile != null) {
            saved = profile
        }
    }
}

private class MemoryGuest : GuestCalorieWriter {
    override fun insertGuest(
        calorieBudget: Int,
        languageCode: String,
        atEpochMillis: Long,
    ) = Unit
}

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}

private fun longQuery(
    driver: SqlDriver,
    sql: String,
): Long? {
    return driver.executeQuery(
        identifier = null,
        sql = sql,
        mapper = { cursor ->
            val value = if (cursor.next().value) {
                cursor.getLong(0)
            } else {
                null
            }
            QueryResult.Value(value)
        },
        parameters = 0,
    ).value
}

private fun stringQuery(
    driver: SqlDriver,
    sql: String,
): String? {
    return driver.executeQuery(
        identifier = null,
        sql = sql,
        mapper = { cursor ->
            val value = if (cursor.next().value) {
                cursor.getString(0)
            } else {
                null
            }
            QueryResult.Value(value)
        },
        parameters = 0,
    ).value
}
