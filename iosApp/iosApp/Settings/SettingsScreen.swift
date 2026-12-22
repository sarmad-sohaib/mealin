import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Pattern: docs/examples/ios-log-water.md
// Codes: docs/decisions/2026-12-06-ios-settings-shows-the-water-unit-code.md
// The lines are the codes and stored numbers on SettingsState.
// The view does not convert millilitres and does not name a language.

struct SettingsScreen: View {
    @State private var held: HeldStore<SettingsStore, SettingsState>
    @State private var recordedIntent = ""

    private var store: SettingsStore { held.store }
    private var state: SettingsState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    init(store: SettingsStore) {
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                codeRow(
                    identifier: "settingsWeightUnit",
                    value: placedCode(String(localized: "settings_weight_unit"), state.weightUnit),
                )
                codeRow(
                    identifier: "settingsWaterUnit",
                    value: placedCode(String(localized: "settings_water_unit"), state.waterUnit),
                )
                codeRow(
                    identifier: "settingsHeightUnit",
                    value: placedCode(String(localized: "settings_height_unit"), state.heightUnit),
                )
                codeRow(
                    identifier: "settingsLanguage",
                    value: placedCode(String(localized: "settings_language"), state.languageCode),
                )
                codeRow(
                    identifier: "settingsHeight",
                    value: placedCount(String(localized: "settings_height"), state.heightCm),
                )
                codeRow(
                    identifier: "settingsAge",
                    value: placedAge(state.ageYears),
                )
                codeRow(
                    identifier: "settingsGender",
                    value: placedCode(String(localized: "settings_gender"), state.gender),
                )
                codeRow(
                    identifier: "settingsActivity",
                    value: placedCode(String(localized: "settings_activity"), state.activityLevel),
                )
                Button {
                    guard let unit = state.waterUnit else {
                        return
                    }
                    let intent = SettingsIntentSetWaterUnit(unit: unit)
                    recordedIntent = recorded(intent)
                    Task {
                        await send(intent)
                    }
                } label: {
                    Text("settings_set_water_unit")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .accessibilityIdentifier("settingsSetWaterUnit")
                Text(recordedIntent)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("settingsRecordedIntent")
            }
            .padding()
            .accessibilityElement(children: .contain)
        }
        .navigationTitle("settings_title")
        .task {
            held.collect(store.state)
        }
    }

    private func codeRow(identifier: String, value: String) -> some View {
        Text(verbatim: value)
            .font(.title2)
            .accessibilityIdentifier(identifier)
    }

    private func send(_ intent: SettingsIntent) async {
        recordedIntent = recorded(intent)
        do {
            try await store.apply(intent: intent)
        } catch {
            recordedIntent = recorded(intent)
        }
    }

    private func recorded(_ intent: SettingsIntent) -> String {
        switch onEnum(of: intent) {
        case .setWeightUnit(let set):
            return "SetWeightUnit \(set.unit)"
        case .setWaterUnit(let set):
            return "SetWaterUnit \(set.unit)"
        case .setHeightUnit(let set):
            return "SetHeightUnit \(set.unit)"
        case .setLanguage(let set):
            return "SetLanguage \(set.languageCode)"
        case .updateProfileField(let update):
            return "UpdateProfileField \(update.fieldName)"
        case .replaceProfile(_):
            return "ReplaceProfile"
        }
    }

    private func placedCode(_ format: String, _ code: String?) -> String {
        guard let code else {
            return ""
        }
        return String(
            format: format,
            locale: Locale(identifier: "en_US_POSIX"),
            code,
        )
    }

    private func placedCount(_ format: String, _ value: Int32) -> String {
        String(
            format: format,
            locale: Locale(identifier: "en_US_POSIX"),
            value,
        )
    }

    private func placedAge(_ age: KotlinInt?) -> String {
        guard let age else {
            return ""
        }
        return placedCount(String(localized: "settings_age"), age.int32Value)
    }
}
