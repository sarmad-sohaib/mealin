package com.sarmad.mealin.activitylog

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Activities: docs/decisions/2026-12-10-activities-show-the-stored-burn.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// The burn is ActivityDayBurn. This store does not call activityCalories.

import com.sarmad.mealin.nutrition.formatDateToInt
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

data class ActivityLine(
    val activityId: Long,
    val name: String,
    val durationMinutes: Long,
)

data class ActivityChoice(
    val id: Long,
    val name: String,
)

data class ActivityLevelChoice(
    val id: Long,
    val name: String,
)

data class ActivityState(
    val burned: Long,
    val logged: List<ActivityLine>,
    val choices: List<ActivityChoice>,
    val selectedActivityId: Long,
    val selectedName: String,
    val levels: List<ActivityLevelChoice>,
    val selectedLevelId: Long,
)

sealed interface ActivityIntent {
    data class OpenActivity(
        val activityId: Long,
    ) : ActivityIntent

    data class SelectLevel(
        val levelId: Long,
    ) : ActivityIntent

    data class Log(
        val minutes: Int,
    ) : ActivityIntent

    data object CloseActivity : ActivityIntent
}

class ActivityStore(
    private val repository: ActivityLogRepository,
    private val clock: Clock,
) {
    private val burn = ActivityDayBurn(logs = repository)
    private val stateFlow = MutableStateFlow(read(selection = Selection.none))
    val state: StateFlow<ActivityState> = stateFlow.asStateFlow()

    suspend fun apply(intent: ActivityIntent) {
        when (intent) {
            is ActivityIntent.OpenActivity -> open(intent.activityId)
            is ActivityIntent.SelectLevel -> selectLevel(intent.levelId)
            is ActivityIntent.Log -> log(intent.minutes)
            ActivityIntent.CloseActivity -> close()
        }
    }

    private fun open(activityId: Long) {
        val choice = repository.activities().firstOrNull { activity ->
            activity.id == activityId
        } ?: return
        val levels = repository.levels(activityId).map { level ->
            ActivityLevelChoice(
                id = level.id,
                name = level.level.orEmpty(),
            )
        }
        val selected = levels.firstOrNull { level ->
            level.name.equals(mediumLevel, ignoreCase = true)
        } ?: levels.firstOrNull()
        stateFlow.value = read(
            selection = Selection(
                activityId = choice.id,
                levelId = selected?.id ?: 0L,
                name = choice.name,
                levels = levels,
            ),
        )
    }

    private fun selectLevel(levelId: Long) {
        val current = stateFlow.value
        if (current.selectedActivityId == 0L) {
            return
        }
        if (current.levels.none { level -> level.id == levelId }) {
            return
        }
        stateFlow.value = current.copy(selectedLevelId = levelId)
    }

    private fun log(minutes: Int) {
        val current = stateFlow.value
        if (current.selectedActivityId == 0L || current.selectedLevelId == 0L || minutes < 1) {
            return
        }
        val at = clock.now().toEpochMilliseconds()
        repository.insert(
            activityId = current.selectedActivityId,
            activityLevelId = current.selectedLevelId,
            durationMinutes = minutes,
            atEpochMillis = at,
        )
        stateFlow.value = read(selection = Selection.none)
    }

    private fun close() {
        if (stateFlow.value.selectedActivityId == 0L) {
            return
        }
        stateFlow.value = read(selection = Selection.none)
    }

    private fun read(selection: Selection): ActivityState {
        val date = activityDay(clock.now())
        val summary = repository.dailySummary(date)
        return ActivityState(
            burned = burn.calories(date).toLong(),
            logged = summary.logged.map { row ->
                ActivityLine(
                    activityId = row.activityId,
                    name = row.activityName,
                    durationMinutes = row.totalDurationMinutes,
                )
            },
            choices = repository.activities().map { activity ->
                ActivityChoice(
                    id = activity.id,
                    name = activity.name,
                )
            },
            selectedActivityId = selection.activityId,
            selectedName = selection.name,
            levels = selection.levels,
            selectedLevelId = selection.levelId,
        )
    }
}

private data class Selection(
    val activityId: Long,
    val levelId: Long,
    val name: String,
    val levels: List<ActivityLevelChoice>,
) {
    companion object {
        val none = Selection(
            activityId = 0L,
            levelId = 0L,
            name = "",
            levels = emptyList(),
        )
    }
}

private fun activityDay(instant: Instant): Int {
    val date = instant.toLocalDateTime(TimeZone.UTC).date
    return formatDateToInt(
        day = date.day,
        month = date.month.number,
        year = date.year,
    )
}

private const val mediumLevel = "medium"
