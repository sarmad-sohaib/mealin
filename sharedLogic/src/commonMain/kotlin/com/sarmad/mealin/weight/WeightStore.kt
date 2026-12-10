package com.sarmad.mealin.weight

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Weight rows: docs/decisions/2026-12-05-weight-rows-are-user-database-version-4.md

import com.sarmad.mealin.nutrition.calculateBMIFromCmAndLbs
import com.sarmad.mealin.nutrition.formatDateToInt
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

enum class WeighInResult {
    Success,
    Failure,
}

data class WeightState(
    val result: WeighInResult?,
    val bmi: Float,
    val goalCompleted: Boolean,
    val goal: String?,
    val calorieBudget: Int?,
    val targetWeightLb: Int,
    val loggedGoalId: Long?,
    val loggedAtEpochMillis: Long?,
    val currentWeightLb: Int = 0,
)

sealed interface WeightIntent {
    data class WeighIn(
        val weightLb: Int,
        val goalId: Long?,
        val updateCurrent: Boolean,
    ) : WeightIntent

    data object CompleteGoal : WeightIntent

    data object SwitchToMaintain : WeightIntent

    data class SetGoal(
        val goal: String,
        val targetWeightLb: Int,
        val calorieBudget: Int,
    ) : WeightIntent
}

class WeightStore(
    private val repository: WeightRepository,
    private val clock: Clock,
) {
    private val stateFlow = MutableStateFlow(read(result = null))
    val state: StateFlow<WeightState> = stateFlow.asStateFlow()

    suspend fun apply(intent: WeightIntent) {
        when (intent) {
            is WeightIntent.WeighIn -> stateFlow.value = read(result = weighIn(intent))
            WeightIntent.CompleteGoal -> {
                repository.completeGoal(goalId = repository.currentGoalId())
                stateFlow.value = read(result = stateFlow.value.result)
            }
            WeightIntent.SwitchToMaintain -> {
                val instant = clock.now()
                repository.switchToMaintain(
                    targetDate = weightLogDate(instant),
                    atEpochMillis = instant.toEpochMilliseconds(),
                )
                stateFlow.value = read(result = stateFlow.value.result)
            }
            is WeightIntent.SetGoal -> {
                if (intent.goal.isBlank() || intent.targetWeightLb < 1) {
                    return
                }
                repository.replaceGoal(
                    goal = intent.goal,
                    targetWeightLb = intent.targetWeightLb,
                    calorieBudget = intent.calorieBudget,
                    atEpochMillis = clock.now().toEpochMilliseconds(),
                )
                stateFlow.value = read(result = stateFlow.value.result)
            }
        }
    }

    private fun weighIn(intent: WeightIntent.WeighIn): WeighInResult {
        if (intent.updateCurrent) {
            return updateCurrent(weightLb = intent.weightLb)
        }
        val instant = clock.now()
        val atEpochMillis = instant.toEpochMilliseconds()
        val goalId = intent.goalId ?: repository.currentGoalId()
        val existingDay = repository.dayId(atEpochMillis = atEpochMillis)
        if (existingDay != null) {
            return written(
                repository.updateWeight(
                    goalId = goalId,
                    weightLb = intent.weightLb,
                    atEpochMillis = atEpochMillis,
                ),
            )
        }
        return written(
            repository.insertWeight(
                goalId = goalId,
                weightLb = intent.weightLb,
                atEpochMillis = atEpochMillis,
                date = weightLogDate(instant),
            ),
        )
    }

    private fun updateCurrent(weightLb: Int): WeighInResult {
        val timestamp = repository.mostRecentTimestamp() ?: return WeighInResult.Failure
        return written(
            repository.updateWeight(
                goalId = repository.currentGoalId(),
                weightLb = weightLb,
                atEpochMillis = timestamp,
            ),
        )
    }

    private fun read(result: WeighInResult?): WeightState {
        val goal = repository.latestGoal()
        return WeightState(
            result = result,
            bmi = (repository.heightCm() to repository.currentWeightLb()).calculateBMIFromCmAndLbs(),
            goalCompleted = goal?.completed == true,
            goal = goal?.goal,
            calorieBudget = goal?.calorieBudget,
            targetWeightLb = goal?.targetWeightLb ?: 0,
            loggedGoalId = repository.goalIdOnLatestLog(),
            loggedAtEpochMillis = repository.mostRecentTimestamp(),
            currentWeightLb = repository.currentWeightLb() ?: 0,
        )
    }
}

private fun written(count: Long): WeighInResult {
    if (count > 0L) {
        return WeighInResult.Success
    }
    return WeighInResult.Failure
}

private fun weightLogDate(instant: Instant): Int {
    val date = instant.toLocalDateTime(TimeZone.UTC).date
    return formatDateToInt(
        day = date.day,
        month = date.month.number,
        year = date.year,
    )
}
