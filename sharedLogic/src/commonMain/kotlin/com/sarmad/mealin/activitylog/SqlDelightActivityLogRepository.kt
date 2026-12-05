package com.sarmad.mealin.activitylog

// Activity log rows: docs/decisions/2026-12-05-activity-log-rows-are-user-database-version-5.md
// Catalog and logs are separate databases: docs/decisions/2026-11-27-offline-catalog-and-logs.md

import com.sarmad.mealin.activitycalories.ActivityWeightLog
import com.sarmad.mealin.activitycalories.activityCalories
import com.sarmad.mealin.db.ActivityLog
import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

class SqlDelightActivityLogRepository(
    private val catalog: CatalogDatabase,
    private val user: UserDatabase,
) : ActivityLogRepository {
    override fun activities(): List<CatalogActivity> {
        return catalog.activityQueries.catalogActivities().executeAsList().map { row ->
            CatalogActivity(
                id = row.id,
                name = row.activityName.orEmpty(),
                categoryName = row.categoryName,
                defaultDurationMinutes = row.defaultDurationMinutes?.toInt(),
                equipmentNeeded = row.equipmentNeeded,
                activityImpactLevel = row.activityImpactLevel,
                indoor = row.indoor.asBoolean(),
                outdoor = row.outdoor.asBoolean(),
                minimumDurationMinutes = row.minimumDurationMinutes?.toInt(),
                muscleGroupsTargeted = row.muscleGroupsTargeted,
                notes = row.notes,
                image = row.imageData,
            )
        }
    }

    override fun levels(activityId: Long): List<ActivityMetLevel> {
        return catalog.activityQueries.levelsForActivity(activityId = activityId)
            .executeAsList()
            .map { row ->
                ActivityMetLevel(
                    id = row.id,
                    activityId = row.activityId ?: activityId,
                    level = row.level,
                    description = row.description,
                    mets = row.mets,
                )
            }
    }

    override fun insert(
        activityId: Long,
        activityLevelId: Long,
        durationMinutes: Int,
        atEpochMillis: Long,
    ): Long {
        return user.transactionWithResult {
            user.activityLogQueries.insertLog(
                activityId = activityId,
                activityLevelId = activityLevelId,
                durationMinutes = durationMinutes.toLong(),
                createdAt = atEpochMillis,
                updatedAt = atEpochMillis,
            )
            user.activityLogQueries.lastInsertedId().executeAsOne()
        }
    }

    override fun delete(
        activityId: Long,
        createdAt: Long,
    ) {
        user.activityLogQueries.deleteLoggedActivity(
            activityId = activityId,
            createdAt = createdAt,
        )
    }

    override fun burnedCalories(date: Int): Double {
        val weights = weightLogs()
        return logsOn(date).sumOf { log ->
            activityCalories(
                mets = mets(log.activityLevelId),
                durationMinutes = log.durationMinutes.toInt(),
                activityAtMillis = log.createdAt,
                weightLogs = weights,
            )
        }
    }

    override fun dailySummary(date: Int): DailyActivitySummary {
        val weights = weightLogs()
        val grouped = logsOn(date).groupBy { log ->
            val detail = activityDetail(log.activityId)
            SummaryKey(
                activityId = log.activityId,
                activityName = detail.name,
                image = detail.image,
                createdAt = log.createdAt,
            )
        }
        val rows = grouped.map { (key, group) ->
            val calories = group.sumOf { log ->
                activityCalories(
                    mets = mets(log.activityLevelId),
                    durationMinutes = log.durationMinutes.toInt(),
                    activityAtMillis = log.createdAt,
                    weightLogs = weights,
                )
            }.roundToInt()
            LoggedActivityTotal(
                activityId = key.activityId,
                activityName = key.activityName,
                image = key.image,
                totalDurationMinutes = group.sumOf { log -> log.durationMinutes },
                totalCaloriesBurned = calories.toLong(),
                createdAt = key.createdAt,
            )
        }
        return DailyActivitySummary(
            logged = rows,
            totalCaloriesBurned = rows.sumOf { row -> row.totalCaloriesBurned },
            totalWorkoutDuration = rows.sumOf { row -> row.totalDurationMinutes },
        )
    }

    private fun logsOn(date: Int): List<ActivityLog> {
        return user.activityLogQueries.logsOnDay(atEpochMillis = utcStart(date)).executeAsList()
    }

    private fun weightLogs(): List<ActivityWeightLog> {
        return user.activityLogQueries.weightLogs().executeAsList().map { row ->
            ActivityWeightLog(
                weightLb = row.weight.toInt(),
                createdAtMillis = row.createdAt,
            )
        }
    }

    private fun mets(levelId: Long): Double {
        return catalog.activityQueries.metsForLevel(levelId = levelId).executeAsOneOrNull()?.mets ?: 0.0
    }

    private fun activityDetail(activityId: Long): ActivityDetail {
        val row = catalog.activityQueries.activityForSummary(activityId = activityId)
            .executeAsOneOrNull()
        return ActivityDetail(
            name = row?.activityName.orEmpty(),
            image = row?.imageData,
        )
    }
}

private data class SummaryKey(
    val activityId: Long,
    val activityName: String,
    val image: String?,
    val createdAt: Long,
)

private data class ActivityDetail(
    val name: String,
    val image: String?,
)

private fun Long?.asBoolean(): Boolean? {
    val value = this ?: return null
    return value != 0L
}

private fun utcStart(date: Int): Long {
    val text = date.toString().padStart(8, '0')
    val day = text.substring(0, 2).toInt()
    val month = text.substring(2, 4).toInt()
    val year = text.substring(4, 8).toInt()
    return LocalDate(
        year = year,
        month = Month.entries[month - 1],
        day = day,
    ).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
}
