package com.sarmad.mealin.onboarding

// Profile rows: docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md
// Plan rows: docs/decisions/2026-12-08-plan-pages-stay-on-the-onboarding-store.md

import com.sarmad.mealin.db.UserDatabase

class SqlDelightOnboardingRepository(
    private val database: UserDatabase,
) : OnboardingRepository {
    override fun profile(): SavedProfile? {
        val profile = database.userProfileQueries.profile().executeAsOneOrNull() ?: return null
        val preference = database.userPreferenceQueries.preference().executeAsOneOrNull()
            ?: return null
        return SavedProfile(
            id = profile.id,
            heightCm = profile.heightCm.toInt(),
            ageYears = profile.ageYears.toInt(),
            gender = profile.gender,
            activityLevel = profile.activityLevel,
            weightUnit = preference.weightUnit,
            waterUnit = preference.waterUnit,
            heightUnit = preference.heightUnit,
            languageCode = preference.languageCode,
            calorieBudget = preference.calorieBudget.toInt(),
            waterTargetMillilitres = preference.waterTargetMillilitres.toInt(),
            targetWeightLb = preference.targetWeightLb.toInt(),
        )
    }

    override fun insertProfile(profile: SavedProfile?) {
        if (profile == null) {
            return
        }
        database.transaction {
            database.userProfileQueries.insertProfile(
                heightCm = profile.heightCm.toLong(),
                ageYears = profile.ageYears.toLong(),
                gender = profile.gender,
                activityLevel = profile.activityLevel,
            )
            database.userPreferenceQueries.insertPreference(
                weightUnit = profile.weightUnit,
                waterUnit = profile.waterUnit,
                heightUnit = profile.heightUnit,
                languageCode = profile.languageCode,
                calorieBudget = profile.calorieBudget.toLong(),
                waterTargetMillilitres = profile.waterTargetMillilitres.toLong(),
                targetWeightLb = profile.targetWeightLb.toLong(),
            )
            val currentWeight = profile.currentWeightLb
            if (currentWeight != null) {
                val goalId = database.weightLogQueries.insertGoal(
                    isCompleted = 0L,
                    targetWeight = profile.targetWeightLb.toLong(),
                    goal = profile.goal,
                    activityLevel = profile.activityLevel,
                    calorieBudget = profile.calorieBudget.toLong(),
                    targetDate = profile.targetDate?.toLong(),
                    updatedAt = profile.loggedAtEpochMillis,
                    createdAt = profile.loggedAtEpochMillis,
                ).value
                database.weightLogQueries.insertLog(
                    goalId = goalId,
                    weightLb = currentWeight.toLong(),
                    date = (profile.logDate ?: 0).toLong(),
                    updatedAt = profile.loggedAtEpochMillis,
                    createdAt = profile.loggedAtEpochMillis,
                )
            }
        }
    }
}
