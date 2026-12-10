package com.sarmad.mealin.weight

// Weight rows: docs/decisions/2026-12-05-weight-rows-are-user-database-version-4.md

import com.sarmad.mealin.db.UserDatabase

class SqlDelightWeightRepository(
    private val database: UserDatabase,
) : WeightRepository {
    override fun mostRecentTimestamp(): Long? {
        return database.weightLogQueries.mostRecentTimestamp().executeAsOneOrNull()
    }

    override fun dayId(atEpochMillis: Long): Long? {
        return database.weightLogQueries.dayId(atEpochMillis = atEpochMillis).executeAsOneOrNull()
    }

    override fun updateWeight(
        goalId: Long,
        weightLb: Int,
        atEpochMillis: Long,
    ): Long {
        return database.weightLogQueries.updateWeight(
            weightLb = weightLb.toLong(),
            goalId = goalId,
            atEpochMillis = atEpochMillis,
        ).value
    }

    override fun insertWeight(
        goalId: Long,
        weightLb: Int,
        atEpochMillis: Long,
        date: Int,
    ): Long {
        return database.weightLogQueries.insertLog(
            goalId = goalId,
            weightLb = weightLb.toLong(),
            date = date.toLong(),
            updatedAt = atEpochMillis,
            createdAt = atEpochMillis,
        ).value
    }

    override fun currentGoalId(): Long {
        return database.weightLogQueries.latestGoalId().executeAsOneOrNull() ?: 0L
    }

    override fun goalIdOnLatestLog(): Long? {
        return database.weightLogQueries.goalIdOnLatestLog().executeAsOneOrNull()
    }

    override fun completeGoal(goalId: Long) {
        database.weightLogQueries.completeGoal(goalId = goalId)
    }

    override fun switchToMaintain(
        targetDate: Int,
        atEpochMillis: Long,
    ) {
        database.weightLogQueries.switchToMaintain(
            targetDate = targetDate.toLong(),
            updatedAt = atEpochMillis,
            createdAt = atEpochMillis,
        )
    }

    override fun heightCm(): Int? {
        return database.weightLogQueries.heightCm().executeAsOneOrNull()?.toInt()
    }

    override fun currentWeightLb(): Int? {
        return database.weightLogQueries.currentWeightLb().executeAsOneOrNull()?.toInt()
    }

    override fun replaceGoal(
        goal: String,
        targetWeightLb: Int,
        calorieBudget: Int,
        atEpochMillis: Long,
    ): Long {
        val written = database.weightLogQueries.replaceGoal(
            targetWeight = targetWeightLb.toLong(),
            goal = goal,
            calorieBudget = calorieBudget.toLong(),
            updatedAt = atEpochMillis,
            createdAt = atEpochMillis,
        ).value
        if (written > 0L) {
            database.settingsQueries.updateTargetWeight(targetWeightLb = targetWeightLb.toLong())
        }
        return written
    }

    override fun latestGoal(): WeightGoal? {
        val row = database.weightLogQueries.latestGoal().executeAsOneOrNull() ?: return null
        return WeightGoal(
            id = row.id,
            completed = row.isCompleted != 0L,
            targetWeightLb = row.targetWeight.toInt(),
            goal = row.goal,
            activityLevel = row.activityLevel,
            calorieBudget = row.calorieBudget?.toInt(),
            targetDate = row.targetDate?.toInt(),
            updatedAtEpochMillis = row.updatedAt,
            createdAtEpochMillis = row.createdAt,
        )
    }
}
