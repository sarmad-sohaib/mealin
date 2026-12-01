package com.sarmad.mealin.settings

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Locale: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Profile rows: docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SettingsState(
    val weightUnit: String?,
    val waterUnit: String?,
    val heightUnit: String?,
    val languageCode: String?,
    val heightCm: Int,
    val ageYears: Int?,
    val gender: String?,
    val activityLevel: String?,
)

sealed interface SettingsIntent {
    data class SetWeightUnit(
        val unit: String,
    ) : SettingsIntent

    data class SetWaterUnit(
        val unit: String,
    ) : SettingsIntent

    data class SetHeightUnit(
        val unit: String,
    ) : SettingsIntent

    data class SetLanguage(
        val languageCode: String,
    ) : SettingsIntent

    data class UpdateProfileField(
        val fieldName: String,
        val value: Any,
    ) : SettingsIntent

    data class ReplaceProfile(
        val heightCm: Int,
        val ageYears: Int,
        val gender: String,
    ) : SettingsIntent
}

class SettingsStore(
    private val repository: SettingsRepository,
) {
    private val stateFlow = MutableStateFlow(read())
    val state: StateFlow<SettingsState> = stateFlow.asStateFlow()

    suspend fun apply(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.SetWeightUnit -> {
                repository.setWeightUnit(intent.unit)
                publish()
            }
            is SettingsIntent.SetWaterUnit -> {
                repository.setWaterUnit(intent.unit)
                publish()
            }
            is SettingsIntent.SetHeightUnit -> {
                repository.setHeightUnit(intent.unit)
                publish()
            }
            is SettingsIntent.SetLanguage -> {
                repository.setLanguageCode(intent.languageCode)
                publish()
            }
            is SettingsIntent.UpdateProfileField -> updateField(intent)
            is SettingsIntent.ReplaceProfile -> {
                repository.replaceProfile(
                    heightCm = intent.heightCm,
                    ageYears = intent.ageYears,
                    gender = intent.gender,
                )
                publish()
            }
        }
    }

    private fun updateField(intent: SettingsIntent.UpdateProfileField) {
        when (intent.fieldName) {
            genderField -> repository.updateGender(intent.value as String)
            heightField -> repository.updateHeight(intent.value as Int)
            ageField -> repository.updateAge(intent.value as Int)
            else -> throw IllegalArgumentException("Invalid field name: ${intent.fieldName}")
        }
        publish()
    }

    private fun publish() {
        stateFlow.value = read()
    }

    private fun read(): SettingsState {
        val profile = repository.profile() ?: return emptyState
        return SettingsState(
            weightUnit = profile.weightUnit,
            waterUnit = profile.waterUnit,
            heightUnit = profile.heightUnit,
            languageCode = profile.languageCode,
            heightCm = profile.heightCm,
            ageYears = profile.ageYears,
            gender = profile.gender,
            activityLevel = profile.activityLevel,
        )
    }
}

private const val genderField = "gender"
private const val heightField = "height"
private const val ageField = "age"

private val emptyState = SettingsState(
    weightUnit = null,
    waterUnit = null,
    heightUnit = null,
    languageCode = null,
    heightCm = 0,
    ageYears = null,
    gender = null,
    activityLevel = null,
)
