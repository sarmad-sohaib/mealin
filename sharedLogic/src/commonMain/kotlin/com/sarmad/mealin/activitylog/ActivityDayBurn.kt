package com.sarmad.mealin.activitylog

// Activity log rows: docs/decisions/2026-12-05-activity-log-rows-are-user-database-version-5.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// Burned calories exclude Health Connect: docs/decisions/2026-11-27-no-store-and-health-services.md
// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md

import com.sarmad.mealin.home.DayBurn
import kotlin.math.roundToInt

class ActivityDayBurn(
    private val logs: ActivityLogRepository,
) : DayBurn {
    override fun calories(date: Int): Int {
        return logs.burnedCalories(date).roundToInt()
    }
}
