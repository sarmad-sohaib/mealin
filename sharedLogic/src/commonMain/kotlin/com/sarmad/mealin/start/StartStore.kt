package com.sarmad.mealin.start

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md
// Plan: docs/decisions/2026-12-08-plan-pages-stay-on-the-onboarding-store.md
// Clock and locale: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md

import com.sarmad.mealin.onboarding.OnboardingRepository
import com.sarmad.mealin.seam.AppLocale
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

enum class StartStep {
    Splash,
    Intro,
    PartOne,
    Guest,
    Today,
}

enum class GuestCalorieBand {
    Losing,
    Maintaining,
    Gaining,
}

enum class GuestPreset {
    Low,
    Medium,
    High,
}

data class StartState(
    val step: StartStep,
    val calorieTarget: Int,
    val band: GuestCalorieBand,
    val preset: GuestPreset?,
    val saved: Boolean,
)

sealed interface StartIntent {
    data object ContinueFromSplash : StartIntent

    data object StartNow : StartIntent

    data object ContinueAsGuest : StartIntent

    data class SelectPreset(
        val preset: GuestPreset,
    ) : StartIntent

    data class AdjustCalories(
        val delta: Int,
    ) : StartIntent

    data object ConfirmGuest : StartIntent

    data object OpenSaved : StartIntent
}

class StartStore(
    private val repository: OnboardingRepository,
    private val guest: GuestCalorieWriter,
    private val locale: AppLocale,
    private val clock: Clock,
    private val io: CoroutineDispatcher,
) {
    private val stateFlow = MutableStateFlow(openingState())
    val state: StateFlow<StartState> = stateFlow.asStateFlow()

    suspend fun apply(intent: StartIntent) {
        when (intent) {
            StartIntent.ContinueFromSplash -> continueFromSplash()
            StartIntent.StartNow -> startNow()
            StartIntent.ContinueAsGuest -> continueAsGuest()
            is StartIntent.SelectPreset -> selectPreset(intent.preset)
            is StartIntent.AdjustCalories -> adjustCalories(intent.delta)
            StartIntent.ConfirmGuest -> confirmGuest()
            StartIntent.OpenSaved -> openSaved()
        }
    }

    private fun openingState(): StartState {
        val profile = repository.profile()
        return if (profile == null) {
            viewState(
                step = StartStep.Splash,
                calories = guestLowCalories,
                saved = false,
            )
        } else {
            viewState(
                step = StartStep.Today,
                calories = profile.calorieBudget,
                saved = true,
            )
        }
    }

    private fun continueFromSplash() {
        if (stateFlow.value.step != StartStep.Splash) {
            return
        }
        publish(step = StartStep.Intro)
    }

    private fun startNow() {
        if (stateFlow.value.step != StartStep.Intro) {
            return
        }
        publish(step = StartStep.PartOne)
    }

    private fun continueAsGuest() {
        if (stateFlow.value.step != StartStep.Intro) {
            return
        }
        publish(step = StartStep.Guest)
    }

    private fun selectPreset(preset: GuestPreset) {
        if (stateFlow.value.step != StartStep.Guest) {
            return
        }
        publish(calories = presetCalories(preset))
    }

    private fun adjustCalories(delta: Int) {
        if (stateFlow.value.step != StartStep.Guest) {
            return
        }
        if (delta != guestCalorieStep && delta != -guestCalorieStep) {
            return
        }
        val next = (stateFlow.value.calorieTarget + delta).coerceIn(
            minimumValue = guestMinimumCalories,
            maximumValue = guestMaximumCalories,
        )
        publish(calories = next)
    }

    private suspend fun confirmGuest() {
        if (stateFlow.value.step != StartStep.Guest) {
            return
        }
        val calories = stateFlow.value.calorieTarget
        if (repository.profile() == null) {
            val atEpochMillis = clock.now().toEpochMilliseconds()
            withContext(io) {
                guest.insertGuest(
                    calorieBudget = calories,
                    languageCode = locale.languageTag,
                    atEpochMillis = atEpochMillis,
                )
            }
        }
        publish(
            step = StartStep.Today,
            calories = calories,
            saved = true,
        )
    }

    private fun openSaved() {
        if (stateFlow.value.step != StartStep.PartOne) {
            return
        }
        val savedProfile = repository.profile() ?: return
        publish(
            step = StartStep.Today,
            calories = savedProfile.calorieBudget,
            saved = true,
        )
    }

    private fun publish(
        step: StartStep = stateFlow.value.step,
        calories: Int = stateFlow.value.calorieTarget,
        saved: Boolean = stateFlow.value.saved,
    ) {
        stateFlow.value = viewState(
            step = step,
            calories = calories,
            saved = saved,
        )
    }

    private fun viewState(
        step: StartStep,
        calories: Int,
        saved: Boolean,
    ): StartState {
        return StartState(
            step = step,
            calorieTarget = calories,
            band = guestBand(calories),
            preset = guestPreset(calories),
            saved = saved,
        )
    }
}

internal fun guestBand(calories: Int): GuestCalorieBand {
    return when {
        calories <= losingThrough -> GuestCalorieBand.Losing
        calories <= maintainingThrough -> GuestCalorieBand.Maintaining
        else -> GuestCalorieBand.Gaining
    }
}

internal fun guestPreset(calories: Int): GuestPreset? {
    return when {
        calories <= lowThrough -> GuestPreset.Low
        calories in mediumFrom..mediumThrough -> GuestPreset.Medium
        calories >= highFrom -> GuestPreset.High
        else -> null
    }
}

internal fun presetCalories(preset: GuestPreset): Int {
    return when (preset) {
        GuestPreset.Low -> guestLowCalories
        GuestPreset.Medium -> guestMediumCalories
        GuestPreset.High -> guestHighCalories
    }
}

internal const val guestLowCalories = 1800
internal const val guestMediumCalories = 2200
internal const val guestHighCalories = 2400
internal const val guestMinimumCalories = 1200
internal const val guestMaximumCalories = 6000

private const val guestCalorieStep = 100
private const val losingThrough = 2199
private const val maintainingThrough = 2399
private const val lowThrough = 1800
private const val mediumFrom = 2200
private const val mediumThrough = 2399
private const val highFrom = 2400
