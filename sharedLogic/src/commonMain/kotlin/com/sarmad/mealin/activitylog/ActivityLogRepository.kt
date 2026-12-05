package com.sarmad.mealin.activitylog

// Activity log rows: docs/decisions/2026-12-05-activity-log-rows-are-user-database-version-5.md
// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md

data class CatalogActivity(
    val id: Long,
    val name: String,
    val categoryName: String?,
    val defaultDurationMinutes: Int?,
    val equipmentNeeded: String?,
    val activityImpactLevel: String?,
    val indoor: Boolean?,
    val outdoor: Boolean?,
    val minimumDurationMinutes: Int?,
    val muscleGroupsTargeted: String?,
    val notes: String?,
    val image: String?,
)

data class ActivityMetLevel(
    val id: Long,
    val activityId: Long,
    val level: String?,
    val description: String?,
    val mets: Double?,
)

data class LoggedActivityTotal(
    val activityId: Long,
    val activityName: String,
    val image: String?,
    val totalDurationMinutes: Long,
    val totalCaloriesBurned: Long,
    val createdAt: Long,
)

data class DailyActivitySummary(
    val logged: List<LoggedActivityTotal>,
    val totalCaloriesBurned: Long,
    val totalWorkoutDuration: Long,
)

interface ActivityLogRepository {
    fun activities(): List<CatalogActivity>

    fun levels(activityId: Long): List<ActivityMetLevel>

    fun insert(
        activityId: Long,
        activityLevelId: Long,
        durationMinutes: Int,
        atEpochMillis: Long,
    ): Long

    fun delete(
        activityId: Long,
        createdAt: Long,
    )

    fun burnedCalories(date: Int): Double

    fun dailySummary(date: Int): DailyActivitySummary
}
