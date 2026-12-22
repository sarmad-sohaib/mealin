import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Progress: docs/decisions/2026-12-10-progress-returns-from-the-goal-steps.md
// The numbers on screen are already on the stores. This file does not convert them.

private let progressGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)

private enum ProgressPage: Hashable {
    case settings
    case goal
    case personal
}

struct ProgressScreen: View {
    private let databases: InstalledDatabases
    @State private var weights: HeldStore<WeightStore, WeightState>
    @State private var settings: HeldStore<SettingsStore, SettingsState>
    @State private var goal: HeldStore<OnboardingStore, OnboardingState>
    @State private var path = NavigationPath()
    @State private var typed = ""
    @State private var goalTail: Task<Void, Never>?
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var weightStore: WeightStore { weights.store }
    private var weightState: WeightState {
        get { weights.state }
        nonmutating set { weights.state = newValue }
    }
    private var settingsState: SettingsState { settings.state }
    private var goalStore: OnboardingStore { goal.store }
    private var goalState: OnboardingState {
        get { goal.state }
        nonmutating set { goal.state = newValue }
    }

    init(databases: InstalledDatabases) {
        self.databases = databases
        let weightStore = WeightStore(
            repository: SqlDelightWeightRepository(database: databases.user),
            clock: SystemClockKt.systemClock(),
        )
        let settingsStore = SettingsStore(
            repository: SqlDelightSettingsRepository(database: databases.user),
        )
        let goalStore = returningGoalStore(
            databases: databases,
            startingWeightLb: weightStore.state.value.currentWeightLb,
        )
        _weights = State(initialValue: HeldStore(store: weightStore, state: weightStore.state.value))
        _settings = State(initialValue: HeldStore(store: settingsStore, state: settingsStore.state.value))
        _goal = State(initialValue: HeldStore(store: goalStore, state: goalStore.state.value))
    }

    var body: some View {
        NavigationStack(path: $path) {
            weightPage
                .navigationDestination(for: ProgressPage.self) { page in
                    switch page {
                    case .settings:
                        settingsPage
                    case .goal:
                        goalPage
                    case .personal:
                        personalPage
                    }
                }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(Color(red: 0xF4 / 255.0, green: 0xFB / 255.0, blue: 0xF7 / 255.0))
        .transaction { transaction in
            if reduceMotion {
                transaction.animation = .easeOut(duration: 0.01)
            }
        }
        .task {
            weights.collect(weightStore.state)
        }
        .task {
            settings.collect(settings.store.state)
        }
        .task {
            goal.collect(goalStore.state)
        }
        .onChange(of: goalState.goalReturned) { _, returned in
            guard returned else { return }
            let goal = goalState.goal
            let target = goalState.storedTargetLb
            let budget = goalState.calorieBudget
            Task {
                try? await weightStore.apply(
                    intent: WeightIntentSetGoal(
                        goal: goal,
                        targetWeightLb: target,
                        calorieBudget: budget,
                    ),
                )
                weightState = weightStore.state.value
                path = NavigationPath()
            }
        }
    }

    private var weightPage: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("home_place_progress")
                    .font(.largeTitle.weight(.semibold))
                    .accessibilityIdentifier("homePlacePageProgress")
                storedLine(
                    title: "progress_weight",
                    value: String(weightState.currentWeightLb),
                    identifier: "progressWeight",
                )
                storedLine(
                    title: "progress_goal",
                    value: weightState.goal ?? "",
                    identifier: "progressGoal",
                )
                storedLine(
                    title: "progress_target",
                    value: String(weightState.targetWeightLb),
                    identifier: "progressTarget",
                )
                TextField(String(localized: "progress_pounds"), text: $typed)
                    .keyboardType(.numberPad)
                    .textFieldStyle(.roundedBorder)
                    .accessibilityIdentifier("progressWeightField")
                actionButton(title: "progress_log", identifier: "progressLog") {
                    guard let pounds = Int32(typed), pounds >= 1 else { return }
                    Task {
                        try? await weightStore.apply(
                            intent: WeightIntentWeighIn(
                                weightLb: pounds,
                                goalId: nil,
                                updateCurrent: false,
                            ),
                        )
                        weightState = weightStore.state.value
                    }
                }
                borderButton(title: "progress_settings", identifier: "progressSettings") {
                    path.append(ProgressPage.settings)
                }
            }
            .padding(24)
        }
    }

    private var settingsPage: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("progress_settings")
                    .font(.title.weight(.semibold))
                storedLine(
                    title: "progress_weight",
                    value: String(weightState.currentWeightLb),
                    identifier: "progressSettingsWeight",
                )
                storedLine(
                    title: "progress_goal",
                    value: weightState.goal ?? "",
                    identifier: "progressSettingsGoal",
                )
                storedLine(
                    title: "progress_target",
                    value: String(weightState.targetWeightLb),
                    identifier: "progressSettingsTarget",
                )
                actionButton(title: "progress_change_goal", identifier: "progressChangeGoal") {
                    let next = returningGoalStore(
                        databases: databases,
                        startingWeightLb: weightStore.state.value.currentWeightLb,
                    )
                    goal.replace(store: next, state: next.state.value, states: next.state)
                    path.append(ProgressPage.goal)
                }
                borderButton(title: "progress_personal", identifier: "progressPersonal") {
                    path.append(ProgressPage.personal)
                }
                borderButton(title: "progress_back", identifier: "progressBack") {
                    pop()
                }
            }
            .padding(24)
        }
    }

    private var goalPage: some View {
        VStack(alignment: .leading, spacing: 8) {
            borderButton(title: "progress_back", identifier: "progressBack") {
                pop()
            }
            GoalScreen(state: goalState) { intent in
                let previous = goalTail
                goalTail = Task {
                    await previous?.value
                    try? await goalStore.apply(intent: intent)
                    goalState = goalStore.state.value
                }
            }
        }
        .padding(.horizontal, 8)
    }

    private var personalPage: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("progress_personal")
                    .font(.title.weight(.semibold))
                storedLine(
                    title: "progress_gender",
                    value: settingsState.gender ?? "",
                    identifier: "progressGender",
                )
                storedLine(
                    title: "progress_age",
                    value: settingsState.ageYears.map { String($0.int32Value) } ?? "",
                    identifier: "progressAge",
                )
                storedLine(
                    title: "progress_height",
                    value: String(settingsState.heightCm),
                    identifier: "progressHeight",
                )
                borderButton(title: "progress_back", identifier: "progressBack") {
                    pop()
                }
            }
            .padding(24)
        }
    }

    private func pop() {
        if !path.isEmpty {
            path.removeLast()
        }
    }

    private func storedLine(title: LocalizedStringKey, value: String, identifier: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(verbatim: value)
                .font(.title.weight(.semibold))
                .accessibilityIdentifier(identifier)
        }
    }

    private func actionButton(
        title: LocalizedStringKey,
        identifier: String,
        action: @escaping () -> Void,
    ) -> some View {
        Button(action: action) {
            Text(title).frame(maxWidth: .infinity)
        }
        .buttonStyle(.borderedProminent)
        .tint(progressGreen)
        .accessibilityIdentifier(identifier)
    }

    private func borderButton(
        title: LocalizedStringKey,
        identifier: String,
        action: @escaping () -> Void,
    ) -> some View {
        Button(action: action) {
            Text(title).frame(maxWidth: .infinity)
        }
        .buttonStyle(.bordered)
        .tint(progressGreen)
        .accessibilityIdentifier(identifier)
    }
}

private func returningGoalStore(
    databases: InstalledDatabases,
    startingWeightLb: Int32,
) -> OnboardingStore {
    OnboardingStore(
        repository: SqlDelightOnboardingRepository(database: databases.user),
        locale: AppLocale(languageTag: Locale.current.identifier(.bcp47)),
        clock: SystemClockKt.systemClock(),
        opening: .gender,
        returnAfterGoal: true,
        startingWeightLb: startingWeightLb,
    )
}
