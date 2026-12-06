import Foundation
import SharedLogic

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Codes: docs/decisions/2026-12-06-ios-settings-shows-the-water-unit-code.md
// The screen shows SettingsState. Nothing here converts a unit.

final class FixedSettingsRepository: NSObject, SettingsRepository {
    private var current: SettingsProfile?

    init(profile: SettingsProfile?) {
        self.current = profile
    }

    func profile() -> SettingsProfile? {
        current
    }

    func setWeightUnit(unit: String) {
        replace(weightUnit: unit)
    }

    func setWaterUnit(unit: String) {
        replace(waterUnit: unit)
    }

    func setHeightUnit(unit: String) {
        replace(heightUnit: unit)
    }

    func setLanguageCode(languageCode: String) {
        replace(languageCode: languageCode)
    }

    func updateGender(gender: String) {
        replace(gender: gender)
    }

    func updateHeight(heightCm: Int32) {
        replace(heightCm: heightCm)
    }

    func updateAge(ageYears: Int32) {
        replace(ageYears: ageYears)
    }

    func replaceProfile(heightCm: Int32, ageYears: Int32, gender: String) {
        replace(heightCm: heightCm, ageYears: ageYears, gender: gender)
    }

    private func replace(
        heightCm: Int32? = nil,
        ageYears: Int32? = nil,
        gender: String? = nil,
        activityLevel: String? = nil,
        weightUnit: String? = nil,
        waterUnit: String? = nil,
        heightUnit: String? = nil,
        languageCode: String? = nil,
    ) {
        guard let current else {
            return
        }
        self.current = SettingsProfile(
            heightCm: heightCm ?? current.heightCm,
            ageYears: ageYears ?? current.ageYears,
            gender: gender ?? current.gender,
            activityLevel: activityLevel ?? current.activityLevel,
            weightUnit: weightUnit ?? current.weightUnit,
            waterUnit: waterUnit ?? current.waterUnit,
            heightUnit: heightUnit ?? current.heightUnit,
            languageCode: languageCode ?? current.languageCode,
        )
    }
}

func makeSettingsStore() -> SettingsStore {
    let fixture = ProcessInfo.processInfo.arguments.contains("-SettingsFixture")
    return SettingsStore(
        repository: FixedSettingsRepository(
            profile: fixture ? fixtureSettingsProfile() : nil,
        ),
    )
}

func fixtureSettingsProfile() -> SettingsProfile {
    SettingsProfile(
        heightCm: 180,
        ageYears: 30,
        gender: "MALE",
        activityLevel: "MOSTLY_SEATED",
        weightUnit: "lb",
        waterUnit: "oz",
        heightUnit: "cm",
        languageCode: "en",
    )
}
