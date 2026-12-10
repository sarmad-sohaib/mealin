package com.sarmad.mealin.onboarding

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Locale: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Profile rows: docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md
// Profile screen: docs/decisions/2026-12-07-profile-is-one-onboarding-step.md
// Goal pages: docs/decisions/2026-12-07-goal-pages-stay-on-the-onboarding-store.md
// Plan pages: docs/decisions/2026-12-08-plan-pages-stay-on-the-onboarding-store.md

import com.sarmad.mealin.budget.OnboardingGoal
import com.sarmad.mealin.budget.OnboardingSex
import com.sarmad.mealin.budget.calorieBudget
import com.sarmad.mealin.nutrition.calculateBMIFromCmAndLbs
import com.sarmad.mealin.nutrition.formatDateToInt
import com.sarmad.mealin.nutrition.cmToFeetInch
import com.sarmad.mealin.nutrition.feetInchToCm
import com.sarmad.mealin.nutrition.getWeightForBmi
import com.sarmad.mealin.nutrition.kgToLbs
import com.sarmad.mealin.nutrition.lbsToKg
import com.sarmad.mealin.seam.AppLocale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

enum class OnboardingStep {
    Gender,
    Age,
    Height,
    Weight,
    Goal,
    Activity,
    Units,
    Weeks,
    Finished,
    Body,
    PartTwo,
    MainGoal,
    TargetWeight,
    Pace,
    Achievable,
    PartThree,
    ActivityLevel,
    Meals,
    MealQuality,
    PredictedWeight,
    PartFour,
    PlanProgress,
    PlanResult,
}

data class OnboardingState(
    val step: OnboardingStep,
    val heightCm: Int,
    val activityLevel: String,
    val waterTargetMillilitres: Int,
    val targetWeightLb: Double,
    val calorieBudget: Int,
    val languageCode: String,
    val saved: Boolean,
    val gender: String = "",
    val ageYears: Int = 0,
    val weightLb: Int = 0,
    val displayedWeightKg: Int = 0,
    val heightFeet: Int = 0,
    val heightInches: Int = 0,
    val heightUnit: String = "",
    val weightUnit: String = "",
    val minimumAge: Int = 12,
    val maximumAge: Int = 100,
    val heightCmMinimum: Int = 120,
    val heightCmMaximum: Int = 250,
    val weightMinimum: Int = 30,
    val weightMaximum: Int = 600,
    val goal: String = "",
    val bmiWhole: Int = 0,
    val bmiTenth: Int = 0,
    val bmiCategory: String = "",
    val loseInsight: String = "",
    val gainInsight: String = "",
    val shapeInsight: String = "",
    val displayedTargetWeight: Int = 0,
    val rulerMinimum: Int = 0,
    val rulerMaximum: Int = 0,
    val paceWhole: Int = 0,
    val paceFraction: Int = 0,
    val paceMinWhole: Int = 0,
    val paceMinFraction: Int = 0,
    val paceMaxWhole: Int = 0,
    val paceMaxFraction: Int = 0,
    val deltaWeight: Int = 0,
    val reachMonth: Int = 0,
    val reachDay: Int = 0,
    val mealCount: Int = 0,
    val mealStop: Int = 0,
    val dietQuality: String = "",
    val dietStop: Int = 0,
    val activityStop: Int = 0,
    val daysEarly: Int = 0,
    val durationWeeks: Int = 0,
    val planBeat: Int = 0,
    val openToday: Boolean = false,
    val storedTargetLb: Int = 0,
    val goalReturned: Boolean = false,
)

data class ProfileHeightChoice(
    val feet: Int,
    val inches: Int,
    val heightCm: Int,
)

sealed interface OnboardingIntent {
    data class SetGender(
        val gender: String?,
    ) : OnboardingIntent

    data class SetAge(
        val ageYears: Int,
    ) : OnboardingIntent

    data class SetHeight(
        val heightCm: Int,
    ) : OnboardingIntent

    data class SetWeightLb(
        val weightLb: Int?,
    ) : OnboardingIntent

    data class SetWeightKg(
        val weightKg: Float,
    ) : OnboardingIntent

    data class SetGoal(
        val goal: String,
    ) : OnboardingIntent

    data class SetActivity(
        val activityLevel: String,
    ) : OnboardingIntent

    data class SetUnits(
        val weightUnit: String,
        val waterUnit: String,
        val heightUnit: String,
    ) : OnboardingIntent

    data class SetWeeks(
        val weeks: Int,
    ) : OnboardingIntent

    data class SetTargetDisplay(
        val amount: Int,
    ) : OnboardingIntent

    data class SetPaceHundredths(
        val hundredths: Int,
    ) : OnboardingIntent

    data object ShowGoals : OnboardingIntent

    data class SetMealStop(
        val stop: Int,
    ) : OnboardingIntent

    data class SetDietQuality(
        val quality: String,
    ) : OnboardingIntent

    data object ShowDiet : OnboardingIntent

    data object ShowPlan : OnboardingIntent

    data object AdvancePlan : OnboardingIntent

    data object OpenToday : OnboardingIntent

    data object Back : OnboardingIntent

    data object Next : OnboardingIntent

    data object Finish : OnboardingIntent
}

class OnboardingStore(
    private val repository: OnboardingRepository,
    private val locale: AppLocale,
    private val clock: Clock,
    private val opening: OnboardingStep = OnboardingStep.Gender,
    private val returnAfterGoal: Boolean = false,
    private val startingWeightLb: Int = 0,
) {
    private val profile = opening == OnboardingStep.Body || returnAfterGoal
    private val returningBody: SavedProfile? = if (returnAfterGoal) repository.profile() else null
    private var gender: String? = when {
        returnAfterGoal -> returningBody?.gender?.takeIf { it.isNotBlank() } ?: maleGender
        profile -> maleGender
        else -> null
    }
    private var ageYears: Int? = when {
        returnAfterGoal -> returningBody?.ageYears?.takeIf { it > 0 } ?: defaultAgeYears
        profile -> defaultAgeYears
        else -> null
    }
    private var heightCm: Int? = when {
        returnAfterGoal -> {
            val stored = returningBody?.heightCm ?: 0
            if (stored > 0) stored else defaultHeightCm(gender ?: maleGender)
        }
        profile -> defaultMaleHeightCm
        else -> null
    }
    private var weightLb: Int? = when {
        returnAfterGoal ->
            if (startingWeightLb > 0) {
                startingWeightLb
            } else {
                defaultWeightLb(gender ?: maleGender)
            }
        profile -> defaultMaleWeightLb
        else -> null
    }
    private var weightKg: Float? = null
    private var goal: String? = null
    private var activityLevel: String = returningBody?.activityLevel?.takeIf { it.isNotBlank() }
        ?: unreadActivityLevel
    private var weightUnit: String? = when {
        returnAfterGoal -> returningBody?.weightUnit?.takeIf { it.isNotBlank() } ?: weightUnitLb
        profile -> weightUnitLb
        else -> null
    }
    private var waterUnit: String? = if (returnAfterGoal) {
        returningBody?.waterUnit?.takeIf { it.isNotBlank() }
    } else {
        null
    }
    private var heightUnit: String? = when {
        returnAfterGoal -> returningBody?.heightUnit?.takeIf { it.isNotBlank() } ?: heightUnitCm
        profile -> heightUnitCm
        else -> null
    }
    private var weeks: Int? = null
    private var heightChosen: Boolean = false
    private var weightChosen: Boolean = false
    private var goalTargetLb: Int? = null
    private var goalTargetChosen: Boolean = false
    private var pacePerWeekLb: Double = 0.0
    private var mealStop: Int = 0
    private var dietQuality: String = ""
    private var adjustedDayCount: Int? = null
    private var earlyDays: Int = 0
    private var planBeat: Int = 0
    private var openToday: Boolean = false
    private var planWritten: Boolean = false
    private var goalReturned: Boolean = false

    private val stateFlow = MutableStateFlow(
        snapshot(
            step = when {
                returnAfterGoal -> OnboardingStep.MainGoal
                profile -> OnboardingStep.Body
                else -> OnboardingStep.Gender
            },
            saved = false,
        ),
    )
    val state: StateFlow<OnboardingState> = stateFlow.asStateFlow()

    suspend fun apply(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.SetGender -> {
                val nextGender = intent.gender
                if (profile && nextGender != null && nextGender != gender) {
                    if (!heightChosen) {
                        heightCm = defaultHeightCm(nextGender)
                    }
                    if (!weightChosen) {
                        weightLb = defaultWeightLb(nextGender)
                    }
                }
                gender = nextGender
                publish()
            }
            is OnboardingIntent.SetAge -> {
                ageYears = if (profile) {
                    intent.ageYears.coerceIn(minimumProfileAge, maximumProfileAge())
                } else {
                    intent.ageYears
                }
                publish()
            }
            is OnboardingIntent.SetHeight -> {
                heightCm = if (profile) {
                    intent.heightCm.coerceIn(heightCmMinimum, heightCmMaximum)
                } else {
                    intent.heightCm
                }
                if (profile) {
                    heightChosen = true
                }
                publish()
            }
            is OnboardingIntent.SetWeightLb -> {
                if (profile) {
                    intent.weightLb?.let { amount ->
                        weightLb = amount.coerceIn(weightMinimum, weightMaximum)
                        weightChosen = true
                        weightUnit = weightUnitLb
                    }
                } else {
                    weightLb = intent.weightLb
                }
                publish()
            }
            is OnboardingIntent.SetWeightKg -> {
                if (profile) {
                    val amount = intent.weightKg.toInt().coerceIn(weightMinimum, weightMaximum)
                    weightLb = kgToLbs(amount)
                    weightChosen = true
                    weightUnit = weightUnitKg
                } else {
                    weightKg = intent.weightKg
                }
                publish()
            }
            is OnboardingIntent.SetGoal -> {
                if (profile && intent.goal != goal) {
                    goalTargetChosen = false
                    goalTargetLb = null
                    pacePerWeekLb = 0.0
                    weeks = null
                }
                goal = intent.goal
                publish()
            }
            is OnboardingIntent.SetActivity -> {
                activityLevel = intent.activityLevel
                publish()
            }
            is OnboardingIntent.SetUnits -> {
                weightUnit = intent.weightUnit
                waterUnit = intent.waterUnit
                heightUnit = intent.heightUnit
                publish()
            }
            is OnboardingIntent.SetWeeks -> {
                weeks = intent.weeks
                publish()
            }
            is OnboardingIntent.SetTargetDisplay -> {
                if (!profile) {
                    return
                }
                val pounds = if (weightUnit == weightUnitKg) {
                    kgToLbs(intent.amount)
                } else {
                    intent.amount
                }
                goalTargetLb = pounds.coerceIn(rulerLowLb(), rulerHighLb())
                goalTargetChosen = true
                pacePerWeekLb = 0.0
                weeks = null
                publish()
            }
            is OnboardingIntent.SetPaceHundredths -> {
                if (!profile) {
                    return
                }
                val ends = paceEnds()
                val clamped = intent.hundredths.coerceIn(ends.minHundredths, ends.maxHundredths)
                val display = clamped / 100.0
                pacePerWeekLb = if (weightUnit == weightUnitKg) {
                    round2(display * poundsPerKilogram)
                } else {
                    round2(display)
                }
                weeks = null
                publish()
            }
            OnboardingIntent.ShowGoals -> {
                if (profile && stateFlow.value.step == OnboardingStep.PartTwo) {
                    publish(step = OnboardingStep.MainGoal)
                }
            }
            is OnboardingIntent.SetMealStop -> {
                if (!profile || stateFlow.value.step != OnboardingStep.Meals) {
                    return
                }
                mealStop = intent.stop.coerceIn(minimumMealStop, maximumMealStop)
                publish()
            }
            is OnboardingIntent.SetDietQuality -> {
                if (!profile || stateFlow.value.step != OnboardingStep.MealQuality) {
                    return
                }
                if (dietStop(intent.quality) == 0) {
                    return
                }
                dietQuality = intent.quality
                publish()
            }
            OnboardingIntent.ShowDiet -> showDiet()
            OnboardingIntent.ShowPlan -> showPlan()
            OnboardingIntent.AdvancePlan -> advancePlan()
            OnboardingIntent.OpenToday -> {
                if (
                    profile &&
                    stateFlow.value.step == OnboardingStep.PlanResult &&
                    stateFlow.value.saved
                ) {
                    openToday = true
                    publish()
                }
            }
            OnboardingIntent.Back -> back()
            OnboardingIntent.Next -> advance()
            OnboardingIntent.Finish -> finish()
        }
    }

    private fun advance() {
        if (!profile) {
            advancePager()
            return
        }
        when (stateFlow.value.step) {
            OnboardingStep.Body -> publish(step = OnboardingStep.PartTwo)
            OnboardingStep.MainGoal -> {
                if (goal == null) {
                    return
                }
                if (goal == maintainWeightGoal) {
                    if (returnAfterGoal) {
                        goalReturned = true
                        publish()
                    } else {
                        publish(step = OnboardingStep.PartThree)
                    }
                } else {
                    publish(step = OnboardingStep.TargetWeight)
                }
            }
            OnboardingStep.TargetWeight -> {
                if (pacePerWeekLb <= 0.0) {
                    pacePerWeekLb = paceEnds().suggestedLb
                }
                publish(step = OnboardingStep.Pace)
            }
            OnboardingStep.Pace -> {
                weeks = weeksForPace()
                publish(step = OnboardingStep.Achievable)
            }
            OnboardingStep.Achievable -> {
                if (returnAfterGoal) {
                    goalReturned = true
                    publish()
                } else {
                    publish(step = OnboardingStep.PartThree)
                }
            }
            OnboardingStep.ActivityLevel -> {
                if (mealStop == 0) {
                    mealStop = defaultMealStop
                }
                publish(step = OnboardingStep.Meals)
            }
            OnboardingStep.Meals -> {
                if (dietQuality.isEmpty()) {
                    dietQuality = balancedIsh
                }
                publish(step = OnboardingStep.MealQuality)
            }
            OnboardingStep.MealQuality -> {
                if (goal == maintainWeightGoal) {
                    publish(step = OnboardingStep.PartFour)
                } else {
                    applyPrediction()
                    publish(step = OnboardingStep.PredictedWeight)
                }
            }
            OnboardingStep.PredictedWeight -> publish(step = OnboardingStep.PartFour)
            else -> Unit
        }
    }

    private fun back() {
        if (!profile) {
            return
        }
        if (returnAfterGoal && stateFlow.value.step == OnboardingStep.MainGoal) {
            return
        }
        val previous = when (stateFlow.value.step) {
            OnboardingStep.MainGoal -> OnboardingStep.Body
            OnboardingStep.TargetWeight -> OnboardingStep.MainGoal
            OnboardingStep.Pace -> OnboardingStep.TargetWeight
            OnboardingStep.Achievable -> OnboardingStep.Pace
            OnboardingStep.ActivityLevel ->
                if (goal == maintainWeightGoal) {
                    OnboardingStep.MainGoal
                } else {
                    OnboardingStep.Achievable
                }
            OnboardingStep.Meals -> OnboardingStep.ActivityLevel
            OnboardingStep.MealQuality -> OnboardingStep.Meals
            OnboardingStep.PredictedWeight -> OnboardingStep.MealQuality
            else -> return
        }
        if (previous == OnboardingStep.Achievable || previous == OnboardingStep.MainGoal) {
            adjustedDayCount = null
            earlyDays = 0
            weeks = if (previous == OnboardingStep.Achievable && pacePerWeekLb > 0.0) {
                weeksForPace()
            } else {
                null
            }
        }
        publish(step = previous)
    }

    private fun advancePager() {
        val index = onboardingSteps.indexOf(stateFlow.value.step)
        if (index < 0 || index == onboardingSteps.lastIndex) {
            return
        }
        publish(step = onboardingSteps[index + 1])
    }

    private fun showDiet() {
        if (!profile || stateFlow.value.step != OnboardingStep.PartThree) {
            return
        }
        if (activityLevel == unreadActivityLevel) {
            activityLevel = moderateActive
        }
        publish(step = OnboardingStep.ActivityLevel)
    }

    private fun showPlan() {
        if (!profile || stateFlow.value.step != OnboardingStep.PartFour) {
            return
        }
        if (goal == maintainWeightGoal) {
            applyMaintainPlan()
        }
        planBeat = 1
        publish(step = OnboardingStep.PlanProgress)
    }

    private fun advancePlan() {
        if (!profile || stateFlow.value.step != OnboardingStep.PlanProgress) {
            return
        }
        when (planBeat) {
            1 -> {
                planBeat = 2
                publish()
            }
            2 -> {
                planBeat = 3
                publish()
            }
            else -> savePlan()
        }
    }

    private fun savePlan() {
        if (goal == maintainWeightGoal) {
            applyMaintainPlan()
        }
        val profile = profileToSave(includePlan = true)
        if (!planWritten) {
            repository.insertProfile(profile)
            planWritten = profile != null
        }
        if (profile == null) {
            publish(saved = false)
            return
        }
        publish(
            step = OnboardingStep.PlanResult,
            saved = true,
        )
    }

    private fun finish() {
        val profile = profileToSave()
        repository.insertProfile(profile)
        if (profile == null) {
            publish(saved = false)
            return
        }
        publish(
            step = OnboardingStep.Finished,
            saved = true,
        )
    }

    private fun profileToSave(includePlan: Boolean = false): SavedProfile? {
        val genderValue = gender ?: return null
        val age = ageYears ?: return null
        val height = heightCm ?: return null
        val kilograms = if (profile) {
            profileKilograms() ?: return null
        } else {
            weightKg ?: return null
        }
        val savedWeightUnit = weightUnit ?: return null
        val savedWaterUnit = waterUnit ?: if (profile) waterUnitMl else return null
        val savedHeightUnit = heightUnit ?: return null
        val weekCount = weeks ?: return null
        if (weekCount == 0 || onboardingGoal(goal) == null) {
            return null
        }
        val today = clock.now().toLocalDateTime(TimeZone.UTC).date
        return SavedProfile(
            id = 0L,
            heightCm = height,
            ageYears = age,
            gender = genderValue,
            activityLevel = activityLevel,
            weightUnit = savedWeightUnit,
            waterUnit = savedWaterUnit,
            heightUnit = savedHeightUnit,
            languageCode = locale.languageTag,
            calorieBudget = calorieBudgetOrZero(),
            waterTargetMillilitres = waterTargetMillilitres(kilograms),
            targetWeightLb = if (profile && goal != null) {
                resolvedGoalTarget()
            } else {
                targetWeightLb().toInt()
            },
            goal = if (includePlan) goal else null,
            currentWeightLb = if (includePlan) currentWeightLb() else null,
            targetDate = if (includePlan) targetDateInt() else null,
            loggedAtEpochMillis = if (includePlan) clock.now().toEpochMilliseconds() else 0L,
            logDate = if (includePlan) {
                formatDateToInt(
                    day = today.day,
                    month = today.month.number,
                    year = today.year,
                )
            } else {
                null
            },
        )
    }

    private fun publish(
        step: OnboardingStep = stateFlow.value.step,
        saved: Boolean = stateFlow.value.saved,
    ) {
        stateFlow.value = snapshot(
            step = step,
            saved = saved,
        )
    }

    private fun snapshot(
        step: OnboardingStep,
        saved: Boolean,
    ): OnboardingState {
        val height = heightCm
        val weight = weightLb
        val feetInches = height?.let { cmToFeetInch(it) }
        val insight = bmiInsight()
        val targetPounds = if (profile && goal != null) resolvedGoalTarget() else 0
        val shownTarget = if (targetPounds == 0) 0 else displayPounds(targetPounds)
        val ruler = if (profile && (goal == looseWeightGoal || goal == gainWeightGoal)) {
            displayPounds(rulerLowLb()) to displayPounds(rulerHighLb())
        } else {
            0 to 0
        }
        val ends = if (profile && (goal == looseWeightGoal || goal == gainWeightGoal)) {
            paceEnds()
        } else {
            null
        }
        val paceHundredths = shownPaceHundredths()
        val paceMin = splitHundredths(ends?.minHundredths ?: 0)
        val paceMax = splitHundredths(ends?.maxHundredths ?: 0)
        val paceShown = splitHundredths(paceHundredths)
        val currentDisplay = displayPounds(currentWeightLb())
        val reach = reachDate()
        val kilograms = if (profile) profileKilograms() else weightKg
        return OnboardingState(
            step = step,
            heightCm = height ?: 0,
            activityLevel = activityLevel,
            waterTargetMillilitres = waterTargetMillilitres(kilograms),
            targetWeightLb = targetWeightLb(),
            calorieBudget = calorieBudgetOrZero(),
            languageCode = locale.languageTag,
            saved = saved,
            gender = gender.orEmpty(),
            ageYears = ageYears ?: 0,
            weightLb = weight ?: 0,
            displayedWeightKg = weight?.let { lbsToKg(it) } ?: 0,
            heightFeet = feetInches?.first ?: 0,
            heightInches = feetInches?.second ?: 0,
            heightUnit = heightUnit.orEmpty(),
            weightUnit = weightUnit.orEmpty(),
            minimumAge = minimumProfileAge,
            maximumAge = maximumProfileAge(),
            heightCmMinimum = heightCmMinimum,
            heightCmMaximum = heightCmMaximum,
            weightMinimum = weightMinimum,
            weightMaximum = weightMaximum,
            goal = goal.orEmpty(),
            bmiWhole = insight.whole,
            bmiTenth = insight.tenth,
            bmiCategory = insight.category,
            loseInsight = insight.lose,
            gainInsight = insight.gain,
            shapeInsight = insight.shape,
            displayedTargetWeight = shownTarget,
            rulerMinimum = minOf(ruler.first, ruler.second),
            rulerMaximum = maxOf(ruler.first, ruler.second),
            paceWhole = paceShown.first,
            paceFraction = paceShown.second,
            paceMinWhole = paceMin.first,
            paceMinFraction = paceMin.second,
            paceMaxWhole = paceMax.first,
            paceMaxFraction = paceMax.second,
            deltaWeight = if (shownTarget == 0) 0 else abs(currentDisplay - shownTarget),
            reachMonth = reach.first,
            reachDay = reach.second,
            mealCount = if (mealStop == 0) 0 else mealStop + 1,
            mealStop = mealStop,
            dietQuality = dietQuality,
            dietStop = dietStop(dietQuality),
            activityStop = activityStop(activityLevel),
            daysEarly = earlyDays,
            durationWeeks = weeks ?: 0,
            planBeat = planBeat,
            openToday = openToday,
            storedTargetLb = targetPounds,
            goalReturned = goalReturned,
        )
    }

    private fun maximumProfileAge(): Int {
        val year = clock.now().toLocalDateTime(TimeZone.UTC).date.year
        return year - oldestBirthYear
    }

    private fun defaultHeightCm(gender: String): Int {
        return if (gender == femaleGender) {
            defaultFemaleHeightCm
        } else {
            defaultMaleHeightCm
        }
    }

    private fun defaultWeightLb(gender: String): Int {
        return if (gender == femaleGender) {
            defaultFemaleWeightLb
        } else {
            defaultMaleWeightLb
        }
    }

    private fun waterTargetMillilitres(weight: Float?): Int {
        if (weight == null) {
            return 0
        }
        val millilitresPerKilogram = if (gender == maleGender) {
            maleMillilitresPerKilogram
        } else {
            femaleMillilitresPerKilogram
        }
        val activityFactor = when (activityLevel) {
            mostlySeated -> seatedWaterFactor
            lightlyActive -> lightlyActiveWaterFactor
            moderateActive -> moderateWaterFactor
            mostlyWalking -> mostlyWalkingWaterFactor
            else -> moderateWaterFactor
        }
        val waterMl = weight * millilitresPerKilogram * activityFactor
        return when {
            waterMl < minimumWaterMillilitres -> minimumWaterMillilitres.toInt()
            waterMl > maximumWaterMillilitres -> maximumWaterMillilitres.toInt()
            else -> waterMl.toInt()
        }
    }

    private fun targetWeightLb(): Double {
        val resolvedGender = gender ?: maleGender
        val heightForCenterCm = if (resolvedGender == femaleGender) {
            defaultFemaleHeightCm
        } else {
            defaultMaleHeightCm
        }
        val defaultWeightLb = if (resolvedGender == maleGender) {
            defaultMaleWeightLb
        } else {
            defaultFemaleWeightLb
        }
        val enteredWeightLb = weightLb
        val currentWeightLb = if (enteredWeightLb == null || enteredWeightLb == 0) {
            defaultWeightLb
        } else {
            enteredWeightLb
        }
        val heightMetres = heightForCenterCm / 100.0
        val currentWeightKg = currentWeightLb * kgPerLb
        val centerWeightKg = centerBmi * (heightMetres * heightMetres)
        val targetWeightKg = when (goal) {
            looseWeightGoal ->
                if (currentWeightKg > centerWeightKg) {
                    centerWeightKg
                } else {
                    currentWeightKg - weightStepKilograms
                }
            gainWeightGoal ->
                if (currentWeightKg < centerWeightKg) {
                    centerWeightKg
                } else {
                    currentWeightKg + weightStepKilograms
                }
            else -> return currentWeightLb.toDouble()
        }
        return targetWeightKg * poundsPerKilogram
    }

    private fun calorieBudgetOrZero(): Int {
        val weekCount = weeks ?: return 0
        if (weekCount == 0) {
            return 0
        }
        val onboardingGoal = onboardingGoal(goal) ?: return 0
        val sex = if (gender == maleGender) {
            OnboardingSex.Male
        } else {
            OnboardingSex.Female
        }
        val target = if (profile && goal != null) {
            resolvedGoalTarget()
        } else {
            targetWeightLb().toInt()
        }
        return calorieBudget(
            sex = sex,
            weightLb = weightLb,
            heightCm = heightCm,
            ageYears = ageYears,
            goal = onboardingGoal,
            targetWeightLb = target,
            weeks = weekCount,
        )
    }

    private fun currentWeightLb(): Int {
        val entered = weightLb
        if (entered == null || entered == 0) {
            return if (gender == femaleGender) defaultFemaleWeightLb else defaultMaleWeightLb
        }
        return entered
    }

    private fun currentHeightCm(): Int {
        val entered = heightCm
        if (entered == null || entered == 0) {
            return if (gender == femaleGender) defaultFemaleHeightCm else defaultMaleHeightCm
        }
        return entered
    }

    private fun displayPounds(pounds: Int): Int {
        if (weightUnit == weightUnitKg) {
            return lbsToKg(pounds)
        }
        return pounds
    }

    private fun resolvedGoalTarget(): Int {
        val current = currentWeightLb()
        if (!profile) {
            return targetWeightLb().toInt()
        }
        if (goalTargetChosen) {
            return (goalTargetLb ?: current).coerceIn(rulerLowLb(), rulerHighLb())
        }
        if (goal == maintainWeightGoal || goal == null) {
            return current
        }
        val suggested = targetWeightLb().toInt()
        val adjusted = when (goal) {
            looseWeightGoal ->
                if ((current - suggested).toDouble() <= targetGapLb) {
                    current - targetGapLb
                } else {
                    suggested.toDouble()
                }
            gainWeightGoal ->
                if ((suggested - current).toDouble() <= targetGapLb) {
                    current + targetGapLb
                } else {
                    suggested.toDouble()
                }
            else -> current.toDouble()
        }
        return adjusted.roundToInt().coerceIn(rulerLowLb(), rulerHighLb())
    }

    private fun rulerLowLb(): Int {
        val absoluteMin = floor(getWeightForBmi(currentHeightCm().toDouble(), lowBmi) + rulerMarginLb).toInt()
        if (goal == gainWeightGoal) {
            return ceil(currentWeightLb() + rulerMarginLb).toInt()
        }
        return absoluteMin
    }

    private fun rulerHighLb(): Int {
        val absoluteMax = ceil(getWeightForBmi(currentHeightCm().toDouble(), highBmi) + rulerMarginLb).toInt()
        if (goal == looseWeightGoal) {
            return floor(currentWeightLb() - rulerMarginLb).toInt()
        }
        return absoluteMax
    }

    private fun weeksForPace(): Int {
        val pounds = abs(currentWeightLb() - resolvedGoalTarget())
        val pace = pacePerWeekLb
        if (pace <= 0.0) {
            return 1
        }
        return (pounds / pace).roundToInt().coerceAtLeast(1)
    }

    private fun shownPaceHundredths(): Int {
        if (pacePerWeekLb <= 0.0) {
            return 0
        }
        val shown = if (weightUnit == weightUnitKg) {
            round2(pacePerWeekLb / poundsPerKilogram)
        } else {
            round2(pacePerWeekLb)
        }
        return hundredths(shown)
    }

    private fun reachDate(): Pair<Int, Int> {
        val days = adjustedDayCount ?: originalDayCount()
        if (days <= 0) {
            return 0 to 0
        }
        val today = clock.now().toLocalDateTime(TimeZone.UTC).date
        val reach = today.plus(DatePeriod(days = days))
        return reach.month.number to reach.day
    }

    private fun originalDayCount(): Int {
        if (!profile || pacePerWeekLb <= 0.0 || goal == null || goal == maintainWeightGoal) {
            return 0
        }
        val pounds = abs(currentWeightLb() - resolvedGoalTarget()).toDouble()
        return ((pounds / pacePerWeekLb) * daysPerWeek).roundToInt()
    }

    private fun applyPrediction() {
        val original = originalDayCount()
        if (original <= 0) {
            return
        }
        val product = dietMultiplier(dietQuality) * activityDateMultiplier(activityLevel)
        val clamped = product.coerceIn(minimumDateMultiplier, maximumDateMultiplier)
        val adjusted = (original.toDouble() / clamped).toLong().toInt()
        adjustedDayCount = adjusted
        earlyDays = original - adjusted
        weeks = (adjusted / daysPerWeek.toInt()).coerceAtLeast(1)
    }

    private fun applyMaintainPlan() {
        adjustedDayCount = maintainPlanDays
        earlyDays = 0
        weeks = maintainPlanWeeks
        if (activityLevel == unreadActivityLevel) {
            activityLevel = moderateActive
        }
    }

    private fun targetDateInt(): Int {
        val days = adjustedDayCount ?: originalDayCount()
        val today = clock.now().toLocalDateTime(TimeZone.UTC).date
        val reach = if (days <= 0) today else today.plus(DatePeriod(days = days))
        return formatDateToInt(
            day = reach.day,
            month = reach.month.number,
            year = reach.year,
        )
    }

    private fun profileKilograms(): Float? {
        val pounds = weightLb
        if (pounds == null || pounds == 0) {
            return weightKg
        }
        return pounds / poundsToKilograms
    }

    private fun bmiInsight(): BmiInsight {
        val bmi = (heightCm to weightLb).calculateBMIFromCmAndLbs()
        if (bmi <= 0f) {
            return BmiInsight()
        }
        val scaled = (bmi * 10f).roundToInt()
        val category = when {
            bmi < underweightCeiling -> underweightCategory
            bmi < healthyCeiling -> healthyCategory
            bmi < overweightCeiling -> overweightCategory
            else -> obeseCategory
        }
        return BmiInsight(
            whole = scaled / 10,
            tenth = scaled % 10,
            category = category,
            lose = "${category}_lose",
            gain = "${category}_gain",
            shape = "${category}_shape",
        )
    }

    private fun paceEnds(): PaceEnds {
        val weightKg = currentWeightLb() / poundsPerKilogram
        val targetKg = resolvedGoalTarget() / poundsPerKilogram
        val limits = weeklyKgLimits(
            weightKg = weightKg,
            heightCm = currentHeightCm().toDouble(),
            ageYears = ageYears ?: defaultAgeYears,
            targetKg = targetKg,
            male = gender != femaleGender,
        )
        val showingKg = weightUnit == weightUnitKg
        val minDisplay = if (showingKg) limits.first else round2(limits.first * poundsPerKilogram)
        val maxDisplay = if (showingKg) limits.third else round2(limits.third * poundsPerKilogram)
        return PaceEnds(
            minHundredths = hundredths(minDisplay),
            maxHundredths = hundredths(maxDisplay),
            suggestedLb = round2(limits.second * poundsPerKilogram),
        )
    }

    private fun weeklyKgLimits(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        targetKg: Double,
        male: Boolean,
    ): Triple<Double, Double, Double> {
        val total = abs(weightKg - targetKg)
        if (total <= 0.0) {
            return Triple(slowestKg, slowestKg, slowestKg)
        }
        val bmr = if (male) {
            (10 * weightKg) + (6.25 * heightCm) - (5 * ageYears) + 5
        } else {
            (10 * weightKg) + (6.25 * heightCm) - (5 * ageYears) - 161
        }
        val tdee = bmr * activityMultiplier
        val maxWeeks = minOf(slowestWeeks, maxOf(fastFloorWeeks, total * 2))
        val minWeeks = maxOf(fastestWeeks, minOf(slowCeilingWeeks, total / weekDivisor))
        var minKg = total / maxWeeks
        var maxKg = total / minWeeks
        var centerKg = total / ((minWeeks + maxWeeks) / 2)
        val maxAllowed = ((tdee - minimumCalories) * daysPerWeek) / caloriesPerKilogram
        maxKg = minOf(maxKg, maxAllowed)
        minKg = maxOf(slowestKg, minKg)
        centerKg = if (minKg >= maxKg) {
            minKg = maxKg * centerFallback
            (minKg + maxKg) / 2
        } else {
            centerKg.coerceIn(minKg, maxKg)
        }
        return Triple(round2(minKg), round2(centerKg), round2(maxKg))
    }
}

private data class BmiInsight(
    val whole: Int = 0,
    val tenth: Int = 0,
    val category: String = "",
    val lose: String = "",
    val gain: String = "",
    val shape: String = "",
)

private data class PaceEnds(
    val minHundredths: Int,
    val maxHundredths: Int,
    val suggestedLb: Double,
)

private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0

private fun hundredths(value: Double): Int = (round2(value) * 100.0).roundToInt()

private fun splitHundredths(value: Int): Pair<Int, Int> {
    val safe = value.coerceAtLeast(0)
    return safe / 100 to safe % 100
}

private val onboardingSteps = listOf(
    OnboardingStep.Gender,
    OnboardingStep.Age,
    OnboardingStep.Height,
    OnboardingStep.Weight,
    OnboardingStep.Goal,
    OnboardingStep.Activity,
    OnboardingStep.Units,
    OnboardingStep.Weeks,
)

private fun dietStop(quality: String): Int {
    return when (quality) {
        highlyProcessed -> 1
        mostlyUnhealthy -> 2
        balancedIsh -> 3
        cleanEating -> 4
        optimizeDiet -> 5
        else -> 0
    }
}

private fun activityStop(level: String): Int {
    return when (level) {
        mostlySeated -> 1
        lightlyActive -> 2
        moderateActive -> 3
        mostlyWalking -> 4
        else -> 0
    }
}

private fun dietMultiplier(quality: String): Double {
    return when (quality) {
        highlyProcessed -> 1.1
        mostlyUnhealthy -> 1.07
        balancedIsh -> 1.05
        cleanEating -> 1.03
        optimizeDiet -> 1.02
        else -> 1.02
    }
}

private fun activityDateMultiplier(level: String): Double {
    return when (level) {
        mostlySeated -> 1.1
        lightlyActive -> 1.07
        moderateActive -> 1.04
        mostlyWalking -> 1.02
        else -> 1.02
    }
}

private fun onboardingGoal(goal: String?): OnboardingGoal? {
    return when (goal) {
        looseWeightGoal -> OnboardingGoal.LooseWeight
        maintainWeightGoal -> OnboardingGoal.MaintainWeight
        gainWeightGoal -> OnboardingGoal.GainWeight
        else -> null
    }
}

private const val unreadActivityLevel = "low"
private const val maleGender = "MALE"
private const val femaleGender = "FEMALE"
private const val looseWeightGoal = "LooseWeight"
private const val maintainWeightGoal = "MaintainWeight"
private const val gainWeightGoal = "GainWeight"
private const val mostlySeated = "MOSTLY_SEATED"
private const val lightlyActive = "LIGHTLY_ACTIVE"
private const val moderateActive = "MODERATE_ACTIVE"
private const val mostlyWalking = "MOSTLY_WALKING"
private const val highlyProcessed = "HIGHLY_PROCESSED"
private const val mostlyUnhealthy = "MOSTLY_UNHEALTHY"
private const val balancedIsh = "BALANCED_ISH"
private const val cleanEating = "CLEAN_EATING"
private const val optimizeDiet = "OPTIMIZE"
private const val waterUnitMl = "ml"
private const val minimumMealStop = 1
private const val maximumMealStop = 4
private const val defaultMealStop = 2
private const val maintainPlanDays = 28
private const val maintainPlanWeeks = 4
private const val minimumDateMultiplier = 1.0
private const val maximumDateMultiplier = 1.15
private const val poundsToKilograms = 2.20462f
private const val centerBmi = 21.7
private const val kgPerLb = 0.45359237
private const val maleMillilitresPerKilogram = 35f
private const val femaleMillilitresPerKilogram = 30f
private const val seatedWaterFactor = 1.0f
private const val lightlyActiveWaterFactor = 1.1f
private const val moderateWaterFactor = 1.2f
private const val mostlyWalkingWaterFactor = 1.3f
private const val minimumWaterMillilitres = 1500f
private const val maximumWaterMillilitres = 4000f
private const val defaultFemaleHeightCm = 162
private const val defaultMaleHeightCm = 175
private const val defaultMaleWeightLb = 172
private const val defaultFemaleWeightLb = 139
private const val defaultAgeYears = 26
private const val minimumProfileAge = 12
private const val oldestBirthYear = 1926
private const val heightCmMinimum = 120
private const val heightCmMaximum = 250
private const val weightMinimum = 30
private const val weightMaximum = 600
private const val heightUnitCm = "cm"
private const val heightUnitFt = "ft"
private const val weightUnitLb = "lb"
private const val weightUnitKg = "kg"
private const val weightStepKilograms = 2.0
private const val rulerMarginLb = 4.4
private const val targetGapLb = 3.0 / 0.453592
private const val lowBmi = 13.0
private const val highBmi = 60.0
private const val daysPerWeek = 7.0
private const val underweightCeiling = 18.5f
private const val healthyCeiling = 25f
private const val overweightCeiling = 30f
private const val underweightCategory = "underweight"
private const val healthyCategory = "healthy"
private const val overweightCategory = "overweight"
private const val obeseCategory = "obese"
private const val slowestKg = 0.1
private const val slowestWeeks = 120.0
private const val fastFloorWeeks = 16.0
private const val fastestWeeks = 4.0
private const val slowCeilingWeeks = 60.0
private const val weekDivisor = 1.5
private const val activityMultiplier = 1.55
private const val minimumCalories = 1000.0
private const val caloriesPerKilogram = 7700.0
private const val centerFallback = 0.75

private val poundsPerKilogram = 1.0 / kgPerLb

fun profileHeightChoices(): List<ProfileHeightChoice> {
    val choices = mutableListOf<ProfileHeightChoice>()
    for (feet in 3..8) {
        for (inches in 0..11) {
            val belowShortest = feet == 3 && inches < 11
            val aboveTallest = feet == 8 && inches > 2
            if (belowShortest || aboveTallest) {
                continue
            }
            choices += ProfileHeightChoice(
                feet = feet,
                inches = inches,
                heightCm = feetInchToCm(feet = feet, inches = inches),
            )
        }
    }
    return choices
}

fun steppedProfileHeight(
    currentCm: Int,
    heightUnit: String,
    delta: Int,
): Int {
    if (heightUnit != heightUnitFt) {
        return currentCm + delta
    }
    val choices = profileHeightChoices()
    if (delta > 0) {
        return choices.firstOrNull { choice -> choice.heightCm > currentCm }?.heightCm ?: currentCm
    }
    if (delta < 0) {
        return choices.lastOrNull { choice -> choice.heightCm < currentCm }?.heightCm ?: currentCm
    }
    return currentCm
}
