package com.sarmad.mealin.weight

// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md
// Weight rows: docs/decisions/2026-12-05-weight-rows-are-user-database-version-4.md

data class WeightGoal(
    val id: Long,
    val completed: Boolean,
    val targetWeightLb: Int,
    val goal: String?,
    val activityLevel: String?,
    val calorieBudget: Int?,
    val targetDate: Int?,
    val updatedAtEpochMillis: Long,
    val createdAtEpochMillis: Long,
)

interface WeightRepository {
    fun mostRecentTimestamp(): Long?

    fun dayId(atEpochMillis: Long): Long?

    fun updateWeight(
        goalId: Long,
        weightLb: Int,
        atEpochMillis: Long,
    ): Long

    fun insertWeight(
        goalId: Long,
        weightLb: Int,
        atEpochMillis: Long,
        date: Int,
    ): Long

    fun currentGoalId(): Long

    fun goalIdOnLatestLog(): Long?

    fun completeGoal(goalId: Long)

    fun switchToMaintain(
        targetDate: Int,
        atEpochMillis: Long,
    )

    fun heightCm(): Int?

    fun currentWeightLb(): Int?

    fun latestGoal(): WeightGoal?

    fun replaceGoal(
        goal: String,
        targetWeightLb: Int,
        calorieBudget: Int,
        atEpochMillis: Long,
    ): Long
}
