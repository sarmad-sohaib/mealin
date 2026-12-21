import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Settings: docs/decisions/2026-12-15-today-opens-the-settings-destinations.md
// The codes and the stored numbers are already on the stores. This file does not convert them.

private let settingsGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)

private enum SettingsPage: Hashable {
    case personal
    case language
    case height
    case weightUnit
    case water
    case weight
    case theme
}

struct InstalledSettings: View {
    let theme: String
    let onTheme: (String) -> Void
    let onBack: () -> Void
    @State private var waterGoalMillilitres: String
    @State private var settingsHeld: HeldStore<SettingsStore, SettingsState>
    @State private var weightHeld: HeldStore<WeightStore, WeightState>
    @Binding var path: NavigationPath

    private var settingsStore: SettingsStore { settingsHeld.store }
    private var settingsState: SettingsState {
        get { settingsHeld.state }
        nonmutating set { settingsHeld.state = newValue }
    }
    private var weightState: WeightState { weightHeld.state }

    init(
        databases: InstalledDatabases,
        theme: String,
        path: Binding<NavigationPath>,
        onTheme: @escaping (String) -> Void,
        onBack: @escaping () -> Void,
    ) {
        let water = WaterStore(
            repository: SqlDelightWaterRepository(
                database: databases.water,
                userDatabase: databases.user,
            ),
            clock: SystemClockKt.systemClock(),
        )
        let settings = SettingsStore(
            repository: SqlDelightSettingsRepository(database: databases.user),
        )
        let weight = WeightStore(
            repository: SqlDelightWeightRepository(database: databases.user),
            clock: SystemClockKt.systemClock(),
        )
        self.theme = theme
        self.onTheme = onTheme
        self.onBack = onBack
        _path = path
        _waterGoalMillilitres = State(initialValue: String(water.state.value.goalMillilitres))
        _settingsHeld = State(initialValue: HeldStore(store: settings, state: settings.state.value))
        _weightHeld = State(initialValue: HeldStore(store: weight, state: weight.state.value))
    }

    var body: some View {
        hub
            .navigationDestination(for: SettingsPage.self) { page in
                    switch page {
                    case .personal:
                        personal
                    case .language:
                        choice(
                            title: "settings_language_title",
                            value: settingsState.languageCode ?? "",
                            valueIdentifier: "settings-language",
                            first: "en",
                            firstIdentifier: "settings-language-en",
                            second: "es",
                            secondIdentifier: "settings-language-es",
                            choose: { code in
                                await send(SettingsIntentSetLanguage(languageCode: code))
                            },
                        )
                    case .height:
                        choice(
                            title: "settings_height_title",
                            value: settingsState.heightUnit ?? "",
                            valueIdentifier: "settings-height-unit",
                            first: "cm",
                            firstIdentifier: "settings-height-cm",
                            second: "ft",
                            secondIdentifier: "settings-height-ft",
                            choose: { code in
                                await send(SettingsIntentSetHeightUnit(unit: code))
                            },
                        )
                    case .weightUnit:
                        choice(
                            title: "settings_weight_unit_title",
                            value: settingsState.weightUnit ?? "",
                            valueIdentifier: "settings-weight-unit",
                            first: "lb",
                            firstIdentifier: "settings-weight-lb",
                            second: "kg",
                            secondIdentifier: "settings-weight-kg",
                            choose: { code in
                                await send(SettingsIntentSetWeightUnit(unit: code))
                            },
                        )
                    case .water:
                        choice(
                            title: "settings_water_title",
                            value: settingsState.waterUnit ?? "",
                            valueIdentifier: "settings-water-unit",
                            first: "ml",
                            firstIdentifier: "settings-water-ml",
                            second: "oz",
                            secondIdentifier: "settings-water-oz",
                            count: waterGoalMillilitres,
                            countIdentifier: "settings-water-goal",
                            choose: { code in
                                await send(SettingsIntentSetWaterUnit(unit: code))
                            },
                        )
                    case .weight:
                        weightPage
                    case .theme:
                        choice(
                            title: "settings_dark_mode",
                            value: theme,
                            valueIdentifier: "settings-theme",
                            first: installedLightTheme,
                            firstIdentifier: "settings-theme-light",
                            second: installedDarkTheme,
                            secondIdentifier: "settings-theme-dark",
                            choose: { code in
                                onTheme(code)
                            },
                        )
                    }
                }
        .task {
            settingsHeld.collect(settingsStore.state)
        }
    }

    private var hub: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                backButton(title: "home_back", identifier: "todayBack", action: onBack)
                Text("home_settings")
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("todayPageSettings")
                destination(
                    title: "settings_personal",
                    identifier: "settings-open-personal",
                    action: { path.append(SettingsPage.personal) },
                )
                destination(
                    title: "settings_language_title",
                    value: settingsState.languageCode ?? "",
                    valueIdentifier: "settings-language",
                    identifier: "settings-open-language",
                    action: { path.append(SettingsPage.language) },
                )
                destination(
                    title: "settings_height_title",
                    value: settingsState.heightUnit ?? "",
                    valueIdentifier: "settings-height-unit",
                    identifier: "settings-open-height",
                    action: { path.append(SettingsPage.height) },
                )
                destination(
                    title: "settings_weight_unit_title",
                    value: settingsState.weightUnit ?? "",
                    valueIdentifier: "settings-weight-unit",
                    identifier: "settings-open-weight-unit",
                    action: { path.append(SettingsPage.weightUnit) },
                )
                destination(
                    title: "settings_water_title",
                    value: settingsState.waterUnit ?? "",
                    valueIdentifier: "settings-water-unit",
                    identifier: "settings-open-water",
                    action: { path.append(SettingsPage.water) },
                )
                destination(
                    title: "settings_weight_settings",
                    identifier: "settings-open-weight",
                    action: { path.append(SettingsPage.weight) },
                )
                destination(
                    title: "settings_dark_mode",
                    value: theme,
                    valueIdentifier: "settings-theme",
                    identifier: "settings-open-theme",
                    action: { path.append(SettingsPage.theme) },
                )
            }
            .padding(24)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private var personal: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                pageBack()
                pageTitle("settings_personal")
                codeLine(settingsState.gender ?? "", identifier: "settings-gender")
                countLine(String(settingsState.ageYears?.int32Value ?? 0), identifier: "settings-age")
                countLine(String(settingsState.heightCm), identifier: "settings-height")
                codeLine(settingsState.heightUnit ?? "", identifier: "settings-height-unit")
            }
            .padding(24)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private var weightPage: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                pageBack()
                pageTitle("settings_weight_settings")
                codeLine(settingsState.weightUnit ?? "", identifier: "settings-weight-unit")
                countLine(String(weightState.currentWeightLb), identifier: "settings-weight-current")
                countLine(String(weightState.targetWeightLb), identifier: "settings-weight-target")
                if let goal = weightState.goal, !goal.isEmpty {
                    codeLine(goal, identifier: "settings-weight-goal")
                }
            }
            .padding(24)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private func choice(
        title: LocalizedStringKey,
        value: String,
        valueIdentifier: String,
        first: String,
        firstIdentifier: String,
        second: String,
        secondIdentifier: String,
        count: String? = nil,
        countIdentifier: String? = nil,
        choose: @escaping (String) async -> Void,
    ) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                pageBack()
                Text(title)
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("settings-page")
                codeLine(value, identifier: valueIdentifier)
                if let count, let countIdentifier {
                    countLine(count, identifier: countIdentifier)
                }
                choiceButton(code: first, identifier: firstIdentifier) {
                    await choose(first)
                }
                choiceButton(code: second, identifier: secondIdentifier) {
                    await choose(second)
                }
            }
            .padding(24)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private func pop() {
        if !path.isEmpty {
            path.removeLast()
        }
    }

    private func pageBack() -> some View {
        backButton(title: "settings_back", identifier: "settings-back") {
            pop()
        }
    }

    private func pageTitle(_ title: LocalizedStringKey) -> some View {
        Text(title)
            .font(.title.weight(.semibold))
            .accessibilityIdentifier("settings-page")
    }

    private func destination(
        title: LocalizedStringKey,
        value: String? = nil,
        valueIdentifier: String? = nil,
        identifier: String,
        action: @escaping () -> Void,
    ) -> some View {
        HStack(spacing: 12) {
            actionButton(title: title, identifier: identifier, action: action)
            if let value, let valueIdentifier {
                codeLine(value, identifier: valueIdentifier)
            }
        }
    }

    @ViewBuilder
    private func backButton(
        title: LocalizedStringKey,
        identifier: String,
        action: @escaping () -> Void,
    ) -> some View {
        if #available(iOS 26, *) {
            Button(action: action) {
                Text(title)
            }
            .buttonStyle(.glassProminent)
            .tint(settingsGreen)
            .accessibilityIdentifier(identifier)
        } else {
            Button(action: action) {
                Text(title)
            }
            .buttonStyle(.borderedProminent)
            .tint(settingsGreen)
            .accessibilityIdentifier(identifier)
        }
    }

    @ViewBuilder
    private func actionButton(
        title: LocalizedStringKey,
        identifier: String,
        action: @escaping () -> Void,
    ) -> some View {
        if #available(iOS 26, *) {
            Button(action: action) {
                Text(title)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(settingsGreen)
            .accessibilityIdentifier(identifier)
        } else {
            Button(action: action) {
                Text(title)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(settingsGreen)
            .accessibilityIdentifier(identifier)
        }
    }

    @ViewBuilder
    private func choiceButton(
        code: String,
        identifier: String,
        action: @escaping () async -> Void,
    ) -> some View {
        if #available(iOS 26, *) {
            Button {
                Task { await action() }
            } label: {
                Text(verbatim: placed(code))
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(settingsGreen)
            .accessibilityIdentifier(identifier)
        } else {
            Button {
                Task { await action() }
            } label: {
                Text(verbatim: placed(code))
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(settingsGreen)
            .accessibilityIdentifier(identifier)
        }
    }

    private func codeLine(_ code: String, identifier: String) -> some View {
        Text(verbatim: placed(code))
            .font(.title2.weight(.semibold))
            .accessibilityIdentifier(identifier)
    }

    private func countLine(_ value: String, identifier: String) -> some View {
        Text(verbatim: value)
            .font(.title2.weight(.semibold))
            .accessibilityIdentifier(identifier)
    }

    private func placed(_ code: String) -> String {
        String(
            format: String(localized: "settings_value"),
            locale: Locale(identifier: "en_US_POSIX"),
            code,
        )
    }

    private func send(_ intent: SettingsIntent) async {
        try? await settingsStore.apply(intent: intent)
        settingsState = settingsStore.state.value
    }
}
