package com.sarmad.mealin.water

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Log date: docs/decisions/2026-11-30-water-log-date-is-utc.md
// Edit: docs/decisions/2026-12-10-water-tracker-edits-a-container.md

import com.sarmad.mealin.nutrition.formatDateToInt
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

data class WaterState(
    val containers: List<WaterContainer>,
    val selectedContainerId: Long,
    val consumedMillilitres: Int,
    val goalMillilitres: Int,
    val remainingMillilitres: Int,
)

sealed interface WaterIntent {
    data class SelectContainer(
        val containerId: Long,
    ) : WaterIntent

    data object LogWater : WaterIntent

    data class EditContainer(
        val containerId: Long,
        val name: String,
        val millilitres: Int,
    ) : WaterIntent
}

class WaterStore(
    private val repository: WaterRepository,
    private val clock: Clock,
) {
    private val stateFlow = MutableStateFlow(read(selectedContainerId = defaultWaterContainerId))
    val state: StateFlow<WaterState> = stateFlow.asStateFlow()

    suspend fun apply(intent: WaterIntent) {
        when (intent) {
            is WaterIntent.SelectContainer -> select(intent.containerId)
            WaterIntent.LogWater -> logSelectedContainer()
            is WaterIntent.EditContainer -> edit(intent)
        }
    }

    private fun edit(intent: WaterIntent.EditContainer) {
        if (intent.millilitres < 1 || intent.name.isBlank()) {
            return
        }
        val current = stateFlow.value
        if (current.containers.none { container -> container.id == intent.containerId }) {
            return
        }
        val instant = clock.now()
        repository.updateContainer(
            containerId = intent.containerId,
            name = intent.name,
            millilitres = intent.millilitres,
            atEpochMillis = instant.toEpochMilliseconds(),
        )
        stateFlow.value = read(selectedContainerId = current.selectedContainerId)
    }

    private fun select(containerId: Long) {
        if (stateFlow.value.containers.none { container -> container.id == containerId }) {
            return
        }
        stateFlow.value = read(selectedContainerId = containerId)
    }

    private fun logSelectedContainer() {
        val current = stateFlow.value
        val selected = current.containers.find { container ->
            container.id == current.selectedContainerId
        } ?: return
        val instant = clock.now()
        repository.logWater(
            containerId = selected.id,
            date = waterLogDate(instant),
            atEpochMillis = instant.toEpochMilliseconds(),
        )
        stateFlow.value = read(selectedContainerId = current.selectedContainerId)
    }

    private fun read(selectedContainerId: Long): WaterState {
        val containers = repository.containers()
        val selected = when {
            containers.any { container -> container.id == selectedContainerId } -> selectedContainerId
            containers.any { container -> container.id == defaultWaterContainerId } -> defaultWaterContainerId
            else -> containers.firstOrNull()?.id ?: defaultWaterContainerId
        }
        val consumed = repository.consumedMillilitres(waterLogDate(clock.now()))
        val goal = repository.goalMillilitres()
        return WaterState(
            containers = containers.toList(),
            selectedContainerId = selected,
            consumedMillilitres = consumed,
            goalMillilitres = goal,
            remainingMillilitres = (goal - consumed).coerceAtLeast(0),
        )
    }
}

private const val defaultWaterContainerId = 2L

private fun waterLogDate(instant: Instant): Int {
    val date = instant.toLocalDateTime(TimeZone.UTC).date
    return formatDateToInt(
        day = date.day,
        month = date.month.number,
        year = date.year,
    )
}
