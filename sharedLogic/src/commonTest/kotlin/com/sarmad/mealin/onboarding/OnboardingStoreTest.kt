package com.sarmad.mealin.onboarding

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Clock and locale: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Business rules: docs/decisions/2026-11-27-test-strategy.md
//
// Water and target weight are the OnboardViewModel formulas in the task
// Outcome. A null profile insert writes nothing, from InsertUserUseCase.
// The unread activity level is "low", from the legacy DAO default.

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.WaterDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.seam.AppLocale
import com.sarmad.mealin.water.SqlDelightWaterRepository
import com.sarmad.mealin.water.WaterStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class OnboardingStoreTest {

    @Test
    fun waterTargetClampsAt1500And4000() = runTest {
        val store = newStore(MemoryOnboardingRepository())

        store.apply(OnboardingIntent.SetGender(gender = "MALE"))
        store.apply(OnboardingIntent.SetWeightKg(weightKg = 40f))
        store.apply(OnboardingIntent.SetActivity(activityLevel = "MOSTLY_SEATED"))
        assertEquals(1500, store.state.value.waterTargetMillilitres)

        store.apply(OnboardingIntent.SetWeightKg(weightKg = 100f))
        store.apply(OnboardingIntent.SetActivity(activityLevel = "MOSTLY_WALKING"))
        assertEquals(4000, store.state.value.waterTargetMillilitres)

        store.apply(OnboardingIntent.SetGender(gender = "FEMALE"))
        store.apply(OnboardingIntent.SetWeightKg(weightKg = 60f))
        store.apply(OnboardingIntent.SetActivity(activityLevel = "MODERATE_ACTIVE"))
        assertEquals(2160, store.state.value.waterTargetMillilitres)

        store.apply(OnboardingIntent.SetWeightKg(weightKg = 50f))
        store.apply(OnboardingIntent.SetActivity(activityLevel = "MOSTLY_SEATED"))
        assertEquals(1500, store.state.value.waterTargetMillilitres)

        store.apply(OnboardingIntent.SetGender(gender = "MALE"))
        store.apply(OnboardingIntent.SetWeightKg(weightKg = 60f))
        store.apply(OnboardingIntent.SetActivity(activityLevel = "LIGHTLY_ACTIVE"))
        assertEquals(2310, store.state.value.waterTargetMillilitres)

        store.apply(OnboardingIntent.SetActivity(activityLevel = "PHYSICALLY_DEMANDING"))
        assertEquals(2520, store.state.value.waterTargetMillilitres)

        store.apply(OnboardingIntent.SetActivity(activityLevel = "low"))
        assertEquals(2520, store.state.value.waterTargetMillilitres)
    }

    @Test
    fun targetWeightIgnoresEnteredHeightAndUsesTheGenderDefault() = runTest {
        val store = newStore(MemoryOnboardingRepository())

        store.apply(OnboardingIntent.SetGender(gender = "MALE"))
        store.apply(OnboardingIntent.SetHeight(heightCm = 200))
        store.apply(OnboardingIntent.SetWeightLb(weightLb = 180))
        store.apply(OnboardingIntent.SetGoal(goal = "LooseWeight"))

        assertEquals(200, store.state.value.heightCm)
        assertEquals(146.5109521132377, store.state.value.targetWeightLb)

        store.apply(OnboardingIntent.SetGender(gender = "FEMALE"))
        store.apply(OnboardingIntent.SetHeight(heightCm = 180))
        store.apply(OnboardingIntent.SetWeightLb(weightLb = 139))
        store.apply(OnboardingIntent.SetGoal(goal = "LooseWeight"))

        assertEquals(180, store.state.value.heightCm)
        assertEquals(125.55211191052443, store.state.value.targetWeightLb)

        store.apply(OnboardingIntent.SetGender(gender = null))
        store.apply(OnboardingIntent.SetHeight(heightCm = 150))
        store.apply(OnboardingIntent.SetWeightLb(weightLb = 0))
        store.apply(OnboardingIntent.SetGoal(goal = "LooseWeight"))

        assertEquals(150, store.state.value.heightCm)
        assertEquals(146.5109521132377, store.state.value.targetWeightLb)

        store.apply(OnboardingIntent.SetGender(gender = null))
        store.apply(OnboardingIntent.SetHeight(heightCm = 190))
        store.apply(OnboardingIntent.SetWeightLb(weightLb = null))
        store.apply(OnboardingIntent.SetGoal(goal = "MaintainWeight"))

        assertEquals(172.0, store.state.value.targetWeightLb)

        store.apply(OnboardingIntent.SetGender(gender = "FEMALE"))
        store.apply(OnboardingIntent.SetHeight(heightCm = 200))
        store.apply(OnboardingIntent.SetWeightLb(weightLb = null))
        store.apply(OnboardingIntent.SetGoal(goal = "MaintainWeight"))

        assertEquals(139.0, store.state.value.targetWeightLb)

        store.apply(OnboardingIntent.SetGender(gender = "MALE"))
        store.apply(OnboardingIntent.SetHeight(heightCm = 200))
        store.apply(OnboardingIntent.SetWeightLb(weightLb = 140))
        store.apply(OnboardingIntent.SetGoal(goal = "LooseWeight"))

        assertEquals(135.59075475630246, store.state.value.targetWeightLb)

        store.apply(OnboardingIntent.SetWeightLb(weightLb = 172))
        store.apply(OnboardingIntent.SetGoal(goal = "GainWeight"))

        assertEquals(176.40924524369754, store.state.value.targetWeightLb)
    }

    @Test
    fun finishedProfilePersistsBudgetWaterAndTargetWeight() = runTest {
        val version1 = inMemorySqlDriver()
        UserDatabase.Schema.migrate(
            driver = version1,
            oldVersion = 0,
            newVersion = 1,
        )
        val version1Tables = tableNames(version1)
        assertTrue("UserProfile" !in version1Tables)
        assertTrue("UserPreference" !in version1Tables)
        assertTrue("WeightLog" !in version1Tables)
        version1.close()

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
        val migrated = tableNames(driver)
        assertTrue("UserProfile" in migrated)
        assertTrue("UserPreference" in migrated)
        assertTrue("WeightLog" !in migrated)

        val database = UserDatabase(driver)
        val repository = SqlDelightOnboardingRepository(database)
        val store = newStore(repository)

        assertEquals(OnboardingStep.Gender, store.state.value.step)
        assertEquals("low", store.state.value.activityLevel)
        store.apply(OnboardingIntent.Finish)
        assertNull(repository.profile())
        assertEquals(false, store.state.value.saved)

        store.apply(OnboardingIntent.SetGender(gender = "MALE"))
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.Age, store.state.value.step)
        store.apply(OnboardingIntent.SetAge(ageYears = 30))
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.SetHeight(heightCm = 180))
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.SetWeightLb(weightLb = 180))
        store.apply(OnboardingIntent.SetWeightKg(weightKg = 70f))
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.SetGoal(goal = "LooseWeight"))
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.SetActivity(activityLevel = "MOSTLY_SEATED"))
        store.apply(OnboardingIntent.Next)
        store.apply(
            OnboardingIntent.SetUnits(
                weightUnit = "lb",
                waterUnit = "ml",
                heightUnit = "cm",
            ),
        )
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.SetWeeks(weeks = 12))
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.Finish)

        assertEquals(OnboardingStep.Finished, store.state.value.step)
        assertEquals(true, store.state.value.saved)
        assertEquals(180, store.state.value.heightCm)
        assertEquals(146.5109521132377, store.state.value.targetWeightLb)
        assertEquals(2450, store.state.value.waterTargetMillilitres)
        assertEquals(1369, store.state.value.calorieBudget)
        assertEquals("MOSTLY_SEATED", store.state.value.activityLevel)
        assertEquals("en", store.state.value.languageCode)

        val saved = repository.profile()
        assertEquals(1L, saved?.id)
        assertEquals(180, saved?.heightCm)
        assertEquals(30, saved?.ageYears)
        assertEquals("MALE", saved?.gender)
        assertEquals("MOSTLY_SEATED", saved?.activityLevel)
        assertEquals("lb", saved?.weightUnit)
        assertEquals("ml", saved?.waterUnit)
        assertEquals("cm", saved?.heightUnit)
        assertEquals("en", saved?.languageCode)
        assertEquals(1369, saved?.calorieBudget)
        assertEquals(2450, saved?.waterTargetMillilitres)
        assertEquals(146, saved?.targetWeightLb)

        val waterDriver = inMemorySqlDriver()
        WaterDatabase.Schema.create(waterDriver)
        val waterStore = WaterStore(
            repository = SqlDelightWaterRepository(
                database = WaterDatabase(waterDriver),
                userDatabase = database,
            ),
            clock = FixedClock(Instant.parse("2026-12-01T00:00:00Z")),
        )
        assertEquals(2450, waterStore.state.value.goalMillilitres)
        waterDriver.close()
        driver.close()
    }
}

private fun newStore(repository: OnboardingRepository): OnboardingStore {
    return OnboardingStore(
        repository = repository,
        locale = AppLocale(languageTag = "en"),
    )
}

private class MemoryOnboardingRepository : OnboardingRepository {
    private var saved: SavedProfile? = null

    override fun profile(): SavedProfile? = saved

    override fun insertProfile(profile: SavedProfile?) {
        if (profile == null) {
            return
        }
        saved = profile
    }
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

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}
