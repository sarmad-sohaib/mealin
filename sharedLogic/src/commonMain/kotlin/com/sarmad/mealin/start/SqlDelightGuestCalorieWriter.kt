package com.sarmad.mealin.start

// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md
// Profile rows: docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md

import com.sarmad.mealin.db.UserDatabase

class SqlDelightGuestCalorieWriter(
    private val database: UserDatabase,
) : GuestCalorieWriter {
    override fun insertGuest(
        calorieBudget: Int,
        languageCode: String,
        atEpochMillis: Long,
    ) {
        database.transaction {
            database.userProfileQueries.insertProfile(
                heightCm = unsetMeasurement,
                ageYears = unsetMeasurement,
                gender = guestGender,
                activityLevel = unsetActivity,
            )
            database.userPreferenceQueries.insertPreference(
                weightUnit = guestWeightUnit,
                waterUnit = guestWaterUnit,
                heightUnit = guestHeightUnit,
                languageCode = languageCode,
                calorieBudget = calorieBudget.toLong(),
                waterTargetMillilitres = guestWaterTargetMillilitres,
                targetWeightLb = guestTargetWeightLb,
            )
            database.weightLogQueries.insertGoal(
                isCompleted = 0L,
                targetWeight = guestTargetWeightLb,
                goal = null,
                activityLevel = null,
                calorieBudget = calorieBudget.toLong(),
                targetDate = null,
                updatedAt = atEpochMillis,
                createdAt = atEpochMillis,
            )
        }
    }
}

private const val unsetMeasurement = 0L
private const val unsetActivity = ""
private const val guestGender = "MALE"
private const val guestWeightUnit = "lb"
private const val guestWaterUnit = "ml"
private const val guestHeightUnit = "cm"
private const val guestWaterTargetMillilitres = 2000L
private const val guestTargetWeightLb = 0L
