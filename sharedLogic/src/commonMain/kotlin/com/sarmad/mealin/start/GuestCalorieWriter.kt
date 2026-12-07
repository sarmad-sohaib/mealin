package com.sarmad.mealin.start

// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md

interface GuestCalorieWriter {
    fun insertGuest(
        calorieBudget: Int,
        languageCode: String,
        atEpochMillis: Long,
    )
}
