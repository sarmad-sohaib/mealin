package com.sarmad.mealin.settings

// Profile rows: docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md

import com.sarmad.mealin.db.UserDatabase

class SqlDelightSettingsRepository(
    private val database: UserDatabase,
) : SettingsRepository {
    override fun profile(): SettingsProfile? {
        val profile = database.userProfileQueries.profile().executeAsOneOrNull() ?: return null
        val preference = database.userPreferenceQueries.preference().executeAsOneOrNull()
            ?: return null
        return SettingsProfile(
            heightCm = profile.heightCm.toInt(),
            ageYears = profile.ageYears.toInt(),
            gender = profile.gender,
            activityLevel = profile.activityLevel,
            weightUnit = preference.weightUnit,
            waterUnit = preference.waterUnit,
            heightUnit = preference.heightUnit,
            languageCode = preference.languageCode,
        )
    }

    override fun setWeightUnit(unit: String) {
        database.settingsQueries.updateWeightUnit(weightUnit = unit)
    }

    override fun setWaterUnit(unit: String) {
        database.settingsQueries.updateWaterUnit(waterUnit = unit)
    }

    override fun setHeightUnit(unit: String) {
        database.settingsQueries.updateHeightUnit(heightUnit = unit)
    }

    override fun setLanguageCode(languageCode: String) {
        database.settingsQueries.updateLanguageCode(languageCode = languageCode)
    }

    override fun updateGender(gender: String) {
        database.settingsQueries.updateGender(gender = gender)
    }

    override fun updateHeight(heightCm: Int) {
        database.settingsQueries.updateHeight(heightCm = heightCm.toLong())
    }

    override fun updateAge(ageYears: Int) {
        database.settingsQueries.updateAge(ageYears = ageYears.toLong())
    }

    override fun replaceProfile(
        heightCm: Int,
        ageYears: Int,
        gender: String,
    ) {
        database.settingsQueries.replaceProfile(
            heightCm = heightCm.toLong(),
            ageYears = ageYears.toLong(),
            gender = gender,
        )
    }
}
