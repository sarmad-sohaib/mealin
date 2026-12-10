package com.sarmad.mealin.onboarding

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Clock and locale: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Business rules: docs/decisions/2026-11-27-test-strategy.md
//
// Water and target weight are the OnboardViewModel formulas in the task
// Outcome. A null profile insert writes nothing, from InsertUserUseCase.
// The unread activity level is "low", from the legacy DAO default.

import app.cash.sqldelight.db.QueryResult
import com.sarmad.mealin.budget.OnboardingGoal
import com.sarmad.mealin.budget.OnboardingSex
import com.sarmad.mealin.budget.calorieBudget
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

    @Test
    fun profileOpensOnCaloSyncDefaultsAndSwapsUntouchedValues() = runTest {
        val store = newStore(
            repository = MemoryOnboardingRepository(),
            opening = OnboardingStep.Body,
        )
        val opened = store.state.value
        assertEquals(OnboardingStep.Body, opened.step)
        assertEquals("MALE", opened.gender)
        assertEquals(26, opened.ageYears)
        assertEquals(175, opened.heightCm)
        assertEquals(5, opened.heightFeet)
        assertEquals(9, opened.heightInches)
        assertEquals(172, opened.weightLb)
        assertEquals(78, opened.displayedWeightKg)
        assertEquals("cm", opened.heightUnit)
        assertEquals("lb", opened.weightUnit)
        assertEquals(12, opened.minimumAge)
        assertEquals(100, opened.maximumAge)
        assertEquals(false, opened.saved)

        store.apply(OnboardingIntent.SetGender(gender = "FEMALE"))
        assertEquals("FEMALE", store.state.value.gender)
        assertEquals(162, store.state.value.heightCm)
        assertEquals(5, store.state.value.heightFeet)
        assertEquals(4, store.state.value.heightInches)
        assertEquals(139, store.state.value.weightLb)
        assertEquals(63, store.state.value.displayedWeightKg)

        store.apply(OnboardingIntent.SetGender(gender = "MALE"))
        assertEquals(175, store.state.value.heightCm)
        assertEquals(172, store.state.value.weightLb)

        store.apply(OnboardingIntent.SetHeight(heightCm = 180))
        store.apply(OnboardingIntent.SetWeightLb(weightLb = 200))
        store.apply(OnboardingIntent.SetGender(gender = "FEMALE"))
        assertEquals(180, store.state.value.heightCm)
        assertEquals(200, store.state.value.weightLb)
        assertEquals("FEMALE", store.state.value.gender)
    }

    @Test
    fun profilePickersClampAndKilogramsStayPounds() = runTest {
        val store = newStore(
            repository = MemoryOnboardingRepository(),
            opening = OnboardingStep.Body,
        )
        store.apply(OnboardingIntent.SetAge(ageYears = 4))
        assertEquals(12, store.state.value.ageYears)
        store.apply(OnboardingIntent.SetAge(ageYears = 400))
        assertEquals(100, store.state.value.ageYears)
        store.apply(OnboardingIntent.SetAge(ageYears = 40))
        assertEquals(40, store.state.value.ageYears)

        store.apply(OnboardingIntent.SetHeight(heightCm = 10))
        assertEquals(120, store.state.value.heightCm)
        store.apply(OnboardingIntent.SetHeight(heightCm = 900))
        assertEquals(250, store.state.value.heightCm)

        store.apply(OnboardingIntent.SetWeightLb(weightLb = 1))
        assertEquals(30, store.state.value.weightLb)
        assertEquals("lb", store.state.value.weightUnit)
        store.apply(OnboardingIntent.SetWeightLb(weightLb = 900))
        assertEquals(600, store.state.value.weightLb)

        store.apply(OnboardingIntent.SetWeightKg(weightKg = 70f))
        assertEquals(154, store.state.value.weightLb)
        assertEquals(70, store.state.value.displayedWeightKg)
        assertEquals("kg", store.state.value.weightUnit)

        val choices = profileHeightChoices()
        assertEquals(3, choices.first().feet)
        assertEquals(11, choices.first().inches)
        assertEquals(8, choices.last().feet)
        assertEquals(2, choices.last().inches)
        assertTrue(choices.none { choice -> choice.feet == 3 && choice.inches == 10 })
        assertTrue(choices.none { choice -> choice.feet == 8 && choice.inches == 3 })
        assertEquals(176, steppedProfileHeight(currentCm = 175, heightUnit = "cm", delta = 1))
        val nextFeet = choices.first { choice -> choice.heightCm > 175 }
        assertEquals(
            nextFeet.heightCm,
            steppedProfileHeight(currentCm = 175, heightUnit = "ft", delta = 1),
        )

        val pager = newStore(MemoryOnboardingRepository())
        pager.apply(OnboardingIntent.SetHeight(heightCm = 10))
        pager.apply(OnboardingIntent.SetAge(ageYears = 4))
        assertEquals(10, pager.state.value.heightCm)
        assertEquals(4, pager.state.value.ageYears)
        assertEquals(OnboardingStep.Gender, pager.state.value.step)
    }

    @Test
    fun profileNextKeepsAnswersOffTheDatabase() = runTest {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val repository = SqlDelightOnboardingRepository(UserDatabase(driver))
        val store = newStore(
            repository = repository,
            opening = OnboardingStep.Body,
        )
        store.apply(OnboardingIntent.SetGender(gender = "FEMALE"))
        store.apply(OnboardingIntent.SetAge(ageYears = 40))
        store.apply(OnboardingIntent.SetHeight(heightCm = 180))
        store.apply(OnboardingIntent.SetWeightLb(weightLb = 150))
        store.apply(OnboardingIntent.Next)

        assertEquals(OnboardingStep.PartTwo, store.state.value.step)
        assertEquals("FEMALE", store.state.value.gender)
        assertEquals(40, store.state.value.ageYears)
        assertEquals(180, store.state.value.heightCm)
        assertEquals(150, store.state.value.weightLb)
        assertEquals(false, store.state.value.saved)
        assertNull(repository.profile())
        driver.close()
    }

    @Test
    fun goalPagesKeepTheTargetAndBudgetOffTheDatabase() = runTest {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val repository = SqlDelightOnboardingRepository(UserDatabase(driver))
        val store = newStore(
            repository = repository,
            opening = OnboardingStep.Body,
        )
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.ShowGoals)
        assertEquals(OnboardingStep.MainGoal, store.state.value.step)
        assertEquals("", store.state.value.goal)
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.MainGoal, store.state.value.step)

        assertEquals(25, store.state.value.bmiWhole)
        assertEquals(5, store.state.value.bmiTenth)
        assertEquals("overweight", store.state.value.bmiCategory)
        assertEquals("overweight_lose", store.state.value.loseInsight)
        assertEquals("overweight_gain", store.state.value.gainInsight)
        assertEquals("overweight_shape", store.state.value.shapeInsight)

        store.apply(OnboardingIntent.SetGoal(goal = "LooseWeight"))
        assertEquals(146, store.state.value.displayedTargetWeight)
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.TargetWeight, store.state.value.step)
        assertEquals(146, store.state.value.displayedTargetWeight)
        assertEquals(172, store.state.value.weightLb)
        store.apply(OnboardingIntent.SetTargetDisplay(amount = 147))
        assertEquals(147, store.state.value.displayedTargetWeight)
        store.apply(
            OnboardingIntent.SetUnits(
                weightUnit = "kg",
                waterUnit = "ml",
                heightUnit = "cm",
            ),
        )
        assertEquals(67, store.state.value.displayedTargetWeight)
        store.apply(
            OnboardingIntent.SetUnits(
                weightUnit = "lb",
                waterUnit = "ml",
                heightUnit = "cm",
            ),
        )
        assertEquals(147, store.state.value.displayedTargetWeight)

        store.apply(OnboardingIntent.Back)
        assertEquals(OnboardingStep.MainGoal, store.state.value.step)
        store.apply(OnboardingIntent.SetGoal(goal = "GainWeight"))
        store.apply(OnboardingIntent.Next)
        assertEquals(179, store.state.value.displayedTargetWeight)
        store.apply(OnboardingIntent.Back)
        store.apply(OnboardingIntent.SetGoal(goal = "LooseWeight"))
        store.apply(OnboardingIntent.Next)
        assertEquals(146, store.state.value.displayedTargetWeight)
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.Pace, store.state.value.step)
        assertEquals(1, store.state.value.paceWhole)
        assertEquals(65, store.state.value.paceFraction)
        assertEquals(1, store.state.value.paceMinWhole)
        assertEquals(10, store.state.value.paceMinFraction)
        assertEquals(3, store.state.value.paceMaxWhole)
        assertEquals(31, store.state.value.paceMaxFraction)
        store.apply(OnboardingIntent.Back)
        assertEquals(OnboardingStep.TargetWeight, store.state.value.step)
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.Achievable, store.state.value.step)
        assertEquals(26, store.state.value.deltaWeight)
        assertEquals(3, store.state.value.reachMonth)
        assertEquals(27, store.state.value.reachDay)
        assertEquals(
            calorieBudget(
                sex = OnboardingSex.Male,
                weightLb = 172,
                heightCm = 175,
                ageYears = 26,
                goal = OnboardingGoal.LooseWeight,
                targetWeightLb = 146,
                weeks = 16,
            ),
            store.state.value.calorieBudget,
        )
        assertEquals(1895, store.state.value.calorieBudget)
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.PartThree, store.state.value.step)
        assertEquals(false, store.state.value.saved)
        assertNull(repository.profile())

        val maintain = newStore(
            repository = repository,
            opening = OnboardingStep.Body,
        )
        maintain.apply(OnboardingIntent.Next)
        maintain.apply(OnboardingIntent.ShowGoals)
        maintain.apply(OnboardingIntent.SetGoal(goal = "MaintainWeight"))
        assertEquals(172, maintain.state.value.displayedTargetWeight)
        maintain.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.PartThree, maintain.state.value.step)
        assertEquals(0, maintain.state.value.calorieBudget)
        assertNull(repository.profile())

        val pager = newStore(MemoryOnboardingRepository())
        pager.apply(OnboardingIntent.ShowGoals)
        pager.apply(OnboardingIntent.Back)
        pager.apply(OnboardingIntent.SetTargetDisplay(amount = 140))
        pager.apply(OnboardingIntent.SetPaceHundredths(hundredths = 120))
        assertEquals(OnboardingStep.Gender, pager.state.value.step)
        driver.close()
    }

    @Test
    fun planAdjustsTheDateAndWritesTheProfileBeforeTheButton() = runTest {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val database = UserDatabase(driver)
        val repository = SqlDelightOnboardingRepository(database)
        val store = newStore(
            repository = repository,
            opening = OnboardingStep.Body,
        )
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.ShowGoals)
        store.apply(OnboardingIntent.SetGoal(goal = "LooseWeight"))
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.PartThree, store.state.value.step)
        assertEquals(false, store.state.value.saved)
        assertNull(repository.profile())

        store.apply(OnboardingIntent.ShowDiet)
        assertEquals(OnboardingStep.ActivityLevel, store.state.value.step)
        assertEquals("MODERATE_ACTIVE", store.state.value.activityLevel)
        assertEquals(3, store.state.value.activityStop)
        store.apply(OnboardingIntent.SetActivity(activityLevel = "MOSTLY_SEATED"))
        assertEquals(1, store.state.value.activityStop)
        store.apply(OnboardingIntent.Next)
        assertEquals(2, store.state.value.mealStop)
        assertEquals(3, store.state.value.mealCount)
        store.apply(OnboardingIntent.SetMealStop(stop = 4))
        assertEquals(5, store.state.value.mealCount)
        store.apply(OnboardingIntent.SetMealStop(stop = 2))
        store.apply(OnboardingIntent.Next)
        assertEquals("BALANCED_ISH", store.state.value.dietQuality)
        assertEquals(3, store.state.value.dietStop)
        store.apply(OnboardingIntent.SetDietQuality(quality = "NOPE"))
        assertEquals("BALANCED_ISH", store.state.value.dietQuality)
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.PredictedWeight, store.state.value.step)
        assertEquals(15, store.state.value.daysEarly)
        store.apply(OnboardingIntent.Back)
        assertEquals(OnboardingStep.MealQuality, store.state.value.step)
        store.apply(OnboardingIntent.SetActivity(activityLevel = "MODERATE_ACTIVE"))
        store.apply(OnboardingIntent.Next)
        assertEquals(10, store.state.value.daysEarly)
        assertEquals(3, store.state.value.reachMonth)
        assertEquals(17, store.state.value.reachDay)
        assertEquals(14, store.state.value.durationWeeks)
        assertEquals(3276, store.state.value.waterTargetMillilitres)
        assertEquals(
            calorieBudget(
                sex = OnboardingSex.Male,
                weightLb = 172,
                heightCm = 175,
                ageYears = 26,
                goal = OnboardingGoal.LooseWeight,
                targetWeightLb = 146,
                weeks = 14,
            ),
            store.state.value.calorieBudget,
        )
        store.apply(OnboardingIntent.Back)
        store.apply(OnboardingIntent.Back)
        store.apply(OnboardingIntent.Back)
        store.apply(OnboardingIntent.Back)
        assertEquals(OnboardingStep.Achievable, store.state.value.step)
        assertEquals(3, store.state.value.reachMonth)
        assertEquals(27, store.state.value.reachDay)
        assertEquals(1895, store.state.value.calorieBudget)
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.ShowDiet)
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.Next)
        store.apply(OnboardingIntent.Next)
        assertEquals(10, store.state.value.daysEarly)
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.PartFour, store.state.value.step)
        assertNull(repository.profile())
        store.apply(OnboardingIntent.ShowPlan)
        assertEquals(1, store.state.value.planBeat)
        store.apply(OnboardingIntent.AdvancePlan)
        store.apply(OnboardingIntent.AdvancePlan)
        assertEquals(3, store.state.value.planBeat)
        assertEquals(false, store.state.value.saved)
        store.apply(OnboardingIntent.AdvancePlan)
        assertEquals(OnboardingStep.PlanResult, store.state.value.step)
        assertEquals(true, store.state.value.saved)
        val saved = repository.profile()
        assertEquals(store.state.value.calorieBudget, saved?.calorieBudget)
        assertEquals(3276, saved?.waterTargetMillilitres)
        assertEquals(146, saved?.targetWeightLb)
        assertEquals("MODERATE_ACTIVE", saved?.activityLevel)
        assertEquals("ml", saved?.waterUnit)
        val goal = database.weightLogQueries.latestGoal().executeAsOne()
        assertEquals("LooseWeight", goal.goal)
        assertEquals(146L, goal.targetWeight)
        assertEquals("MODERATE_ACTIVE", goal.activityLevel)
        assertEquals(saved?.calorieBudget?.toLong(), goal.calorieBudget)
        assertEquals(17032027L, goal.targetDate)
        assertEquals(172L, database.weightLogQueries.currentWeightLb().executeAsOne())
        assertEquals(7122026L, longCell(driver = driver, sql = "SELECT date FROM WeightLog"))
        store.apply(OnboardingIntent.AdvancePlan)
        store.apply(OnboardingIntent.OpenToday)
        assertEquals(true, store.state.value.openToday)
        assertEquals(1L, countRows(driver = driver, table = "WeightGoal"))
        assertEquals(1L, countRows(driver = driver, table = "WeightLog"))

        val maintainDriver = inMemorySqlDriver()
        UserDatabase.Schema.create(maintainDriver)
        val maintainRepository = SqlDelightOnboardingRepository(UserDatabase(maintainDriver))
        val maintain = newStore(
            repository = maintainRepository,
            opening = OnboardingStep.Body,
        )
        maintain.apply(OnboardingIntent.Next)
        maintain.apply(OnboardingIntent.ShowGoals)
        maintain.apply(OnboardingIntent.SetGoal(goal = "MaintainWeight"))
        maintain.apply(OnboardingIntent.Next)
        maintain.apply(OnboardingIntent.ShowDiet)
        maintain.apply(OnboardingIntent.Next)
        maintain.apply(OnboardingIntent.Next)
        maintain.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.PartFour, maintain.state.value.step)
        assertEquals(0, maintain.state.value.daysEarly)
        maintain.apply(OnboardingIntent.ShowPlan)
        assertEquals(4, maintain.state.value.durationWeeks)
        assertEquals(1, maintain.state.value.reachMonth)
        assertEquals(4, maintain.state.value.reachDay)
        assertEquals(
            calorieBudget(
                sex = OnboardingSex.Male,
                weightLb = 172,
                heightCm = 175,
                ageYears = 26,
                goal = OnboardingGoal.MaintainWeight,
                targetWeightLb = 172,
                weeks = 4,
            ),
            maintain.state.value.calorieBudget,
        )
        maintain.apply(OnboardingIntent.AdvancePlan)
        maintain.apply(OnboardingIntent.AdvancePlan)
        maintain.apply(OnboardingIntent.AdvancePlan)
        val maintainSaved = maintainRepository.profile()
        assertEquals(maintain.state.value.calorieBudget, maintainSaved?.calorieBudget)
        assertEquals(3276, maintainSaved?.waterTargetMillilitres)
        assertEquals(172, maintainSaved?.targetWeightLb)
        val maintainGoal = UserDatabase(maintainDriver).weightLogQueries.latestGoal().executeAsOne()
        assertEquals("MaintainWeight", maintainGoal.goal)
        assertEquals(4012027L, maintainGoal.targetDate)
        assertEquals(172L, longCell(driver = maintainDriver, sql = "SELECT weight FROM WeightLog"))

        val ignored = newStore(MemoryOnboardingRepository())
        ignored.apply(OnboardingIntent.ShowDiet)
        ignored.apply(OnboardingIntent.ShowPlan)
        ignored.apply(OnboardingIntent.AdvancePlan)
        ignored.apply(OnboardingIntent.SetMealStop(stop = 3))
        ignored.apply(OnboardingIntent.SetDietQuality(quality = "OPTIMIZE"))
        ignored.apply(OnboardingIntent.OpenToday)
        assertEquals(OnboardingStep.Gender, ignored.state.value.step)
        assertEquals(false, ignored.state.value.openToday)
        driver.close()
        maintainDriver.close()
    }

    @Test
    fun returningGoalStopsOnTheAchievableStep() = runTest {
        val store = OnboardingStore(
            repository = MemoryOnboardingRepository(),
            locale = AppLocale(languageTag = "en"),
            clock = FixedClock(Instant.parse("2026-12-07T00:00:00Z")),
            returnAfterGoal = true,
            startingWeightLb = 180,
        )
        assertEquals(OnboardingStep.MainGoal, store.state.value.step)
        assertEquals(180, store.state.value.weightLb)
        assertEquals(false, store.state.value.goalReturned)

        store.apply(OnboardingIntent.SetGoal(goal = "LooseWeight"))
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.TargetWeight, store.state.value.step)
        val target = store.state.value.storedTargetLb
        assertTrue(target > 0)
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.Pace, store.state.value.step)
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.Achievable, store.state.value.step)
        assertEquals(false, store.state.value.goalReturned)
        assertTrue(store.state.value.calorieBudget > 0)
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.Achievable, store.state.value.step)
        assertEquals(true, store.state.value.goalReturned)
        assertEquals("LooseWeight", store.state.value.goal)
        assertEquals(target, store.state.value.storedTargetLb)
        assertEquals(false, store.state.value.saved)

        store.apply(OnboardingIntent.Back)
        assertEquals(OnboardingStep.Pace, store.state.value.step)
    }

    @Test
    fun returningMaintainStopsOnTheMainGoal() = runTest {
        val store = OnboardingStore(
            repository = MemoryOnboardingRepository(),
            locale = AppLocale(languageTag = "en"),
            clock = FixedClock(Instant.parse("2026-12-07T00:00:00Z")),
            returnAfterGoal = true,
            startingWeightLb = 180,
        )
        store.apply(OnboardingIntent.Back)
        assertEquals(OnboardingStep.MainGoal, store.state.value.step)
        store.apply(OnboardingIntent.SetGoal(goal = "MaintainWeight"))
        store.apply(OnboardingIntent.Next)
        assertEquals(OnboardingStep.MainGoal, store.state.value.step)
        assertEquals(true, store.state.value.goalReturned)
        assertEquals("MaintainWeight", store.state.value.goal)
        assertEquals(180, store.state.value.storedTargetLb)
    }
}

private fun newStore(
    repository: OnboardingRepository,
    opening: OnboardingStep = OnboardingStep.Gender,
): OnboardingStore {
    return OnboardingStore(
        repository = repository,
        locale = AppLocale(languageTag = "en"),
        clock = FixedClock(Instant.parse("2026-12-07T00:00:00Z")),
        opening = opening,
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

private fun longCell(
    driver: SqlDriver,
    sql: String,
): Long? {
    return driver.executeQuery(
        identifier = null,
        sql = sql,
        mapper = { cursor ->
            val value = if (cursor.next().value) cursor.getLong(0) else null
            QueryResult.Value(value)
        },
        parameters = 0,
    ).value
}

private fun countRows(
    driver: SqlDriver,
    table: String,
): Long {
    return driver.executeQuery(
        identifier = null,
        sql = "SELECT COUNT(*) FROM $table",
        mapper = { cursor ->
            check(cursor.next().value)
            QueryResult.Value(cursor.getLong(0) ?: 0L)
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

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}
