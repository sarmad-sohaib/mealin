package com.sarmad.mealin.onboarding

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Locale: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Profile rows: docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md

import com.sarmad.mealin.budget.OnboardingGoal
import com.sarmad.mealin.budget.OnboardingSex
import com.sarmad.mealin.budget.calorieBudget
import com.sarmad.mealin.seam.AppLocale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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

    data object Next : OnboardingIntent

    data object Finish : OnboardingIntent
}

class OnboardingStore(
    private val repository: OnboardingRepository,
    private val locale: AppLocale,
) {
    private var gender: String? = null
    private var ageYears: Int? = null
    private var heightCm: Int? = null
    private var weightLb: Int? = null
    private var weightKg: Float? = null
    private var goal: String? = null
    private var activityLevel: String = unreadActivityLevel
    private var weightUnit: String? = null
    private var waterUnit: String? = null
    private var heightUnit: String? = null
    private var weeks: Int? = null

    private val stateFlow = MutableStateFlow(
        snapshot(
            step = OnboardingStep.Gender,
            saved = false,
        ),
    )
    val state: StateFlow<OnboardingState> = stateFlow.asStateFlow()

    suspend fun apply(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.SetGender -> {
                gender = intent.gender
                publish()
            }
            is OnboardingIntent.SetAge -> {
                ageYears = intent.ageYears
                publish()
            }
            is OnboardingIntent.SetHeight -> {
                heightCm = intent.heightCm
                publish()
            }
            is OnboardingIntent.SetWeightLb -> {
                weightLb = intent.weightLb
                publish()
            }
            is OnboardingIntent.SetWeightKg -> {
                weightKg = intent.weightKg
                publish()
            }
            is OnboardingIntent.SetGoal -> {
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
            OnboardingIntent.Next -> advance()
            OnboardingIntent.Finish -> finish()
        }
    }

    private fun advance() {
        val index = onboardingSteps.indexOf(stateFlow.value.step)
        if (index < 0 || index == onboardingSteps.lastIndex) {
            return
        }
        publish(step = onboardingSteps[index + 1])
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

    private fun profileToSave(): SavedProfile? {
        val genderValue = gender ?: return null
        val age = ageYears ?: return null
        val height = heightCm ?: return null
        val kilograms = weightKg ?: return null
        val savedWeightUnit = weightUnit ?: return null
        val savedWaterUnit = waterUnit ?: return null
        val savedHeightUnit = heightUnit ?: return null
        val weekCount = weeks ?: return null
        if (weekCount == 0 || onboardingGoal(goal) == null) {
            return null
        }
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
            targetWeightLb = targetWeightLb().toInt(),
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
        return OnboardingState(
            step = step,
            heightCm = heightCm ?: 0,
            activityLevel = activityLevel,
            waterTargetMillilitres = waterTargetMillilitres(weightKg),
            targetWeightLb = targetWeightLb(),
            calorieBudget = calorieBudgetOrZero(),
            languageCode = locale.languageTag,
            saved = saved,
        )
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
        return calorieBudget(
            sex = sex,
            weightLb = weightLb,
            heightCm = heightCm,
            ageYears = ageYears,
            goal = onboardingGoal,
            targetWeightLb = targetWeightLb().toInt(),
            weeks = weekCount,
        )
    }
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
private const val weightStepKilograms = 2.0

private val poundsPerKilogram = 1.0 / kgPerLb
