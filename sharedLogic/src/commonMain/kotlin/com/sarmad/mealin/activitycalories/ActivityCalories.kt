package com.sarmad.mealin.activitycalories

// ActivitiesDao: mets * (weightLb * 0.45359237) * (durationMinutes / 60.0)
// Day: date(createdAt / 1000, 'unixepoch')

private const val POUNDS_TO_KILOGRAMS = 0.45359237
private const val FALLBACK_WEIGHT_LB = 154
private const val MILLIS_PER_SECOND = 1_000L
private const val SECONDS_PER_UTC_DAY = 86_400L

data class ActivityWeightLog(
    val weightLb: Int,
    val createdAtMillis: Long,
)

fun activityCalories(
    mets: Double,
    durationMinutes: Int,
    activityAtMillis: Long,
    weightLogs: List<ActivityWeightLog>,
): Double {
    val weightLb = weightLbForActivity(
        activityAtMillis = activityAtMillis,
        weightLogs = weightLogs,
    )
    return mets * (weightLb * POUNDS_TO_KILOGRAMS) * (durationMinutes / 60.0)
}

private fun weightLbForActivity(
    activityAtMillis: Long,
    weightLogs: List<ActivityWeightLog>,
): Int {
    val activityDay = utcUnixDay(activityAtMillis)
    val onOrBeforeDay = weightLogs
        .filter { log ->
            log.weightLb > 0 && utcUnixDay(log.createdAtMillis) <= activityDay
        }
        .maxByOrNull { log -> log.createdAtMillis }
    if (onOrBeforeDay != null) {
        return onOrBeforeDay.weightLb
    }
    val latestPositive = weightLogs
        .filter { log -> log.weightLb > 0 }
        .maxByOrNull { log -> log.createdAtMillis }
    if (latestPositive != null) {
        return latestPositive.weightLb
    }
    return FALLBACK_WEIGHT_LB
}

private fun utcUnixDay(epochMillis: Long): Long {
    val seconds = epochMillis / MILLIS_PER_SECOND
    return seconds.floorDiv(SECONDS_PER_UTC_DAY)
}
