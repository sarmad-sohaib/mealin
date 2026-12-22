import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Activities: docs/decisions/2026-12-10-activities-show-the-stored-burn.md
// The numbers on screen are already on the store. This file does not multiply a MET.

private let activityGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)

private enum ActivityPage: Hashable {
    case list
    case log
}

struct ActivityScreen: View {
    @State private var held: HeldStore<ActivityStore, ActivityState>
    @State private var path = NavigationPath()
    @State private var typed = ""
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var store: ActivityStore { held.store }
    private var activityState: ActivityState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    init(databases: InstalledDatabases) {
        let store = ActivityStore(
            repository: SqlDelightActivityLogRepository(
                catalog: databases.catalog,
                user: databases.user,
            ),
            clock: SystemClockKt.systemClock(),
        )
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        NavigationStack(path: $path) {
            todayPage
                .navigationDestination(for: ActivityPage.self) { page in
                    switch page {
                    case .list:
                        listPage
                    case .log:
                        logPage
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
            held.collect(store.state)
        }
    }

    private var todayPage: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("home_place_activities")
                    .font(.largeTitle.weight(.semibold))
                    .accessibilityIdentifier("homePlacePageActivities")
                Text("activity_burned")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.secondary)
                Text(verbatim: "\(activityState.burned)")
                    .font(.largeTitle.weight(.semibold))
                    .accessibilityIdentifier("activityBurn")
                ForEach(Array(Array(activityState.logged).enumerated()), id: \.offset) { _, line in
                    Text(verbatim: line.name)
                        .font(.title2.weight(.semibold))
                        .accessibilityIdentifier("activityLoggedName")
                    Text(verbatim: "\(line.durationMinutes)")
                        .foregroundStyle(.secondary)
                }
                actionButton(title: "activity_list", identifier: "activityOpenList") {
                    path.append(ActivityPage.list)
                }
            }
            .padding(24)
        }
    }

    private var listPage: some View {
        List {
            borderButton(title: "activity_back", identifier: "activityBack") {
                pop()
            }
            Text("activity_list")
                .font(.title.weight(.semibold))
            ForEach(Array(activityState.choices), id: \.id) { choice in
                Button {
                    Task { await open(choice.id) }
                } label: {
                    Text(verbatim: choice.name)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .accessibilityIdentifier("activityChoice\(choice.id)")
            }
        }
    }

    private var logPage: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                borderButton(title: "activity_back", identifier: "activityBack") {
                    Task { await closeLog() }
                }
                Text(verbatim: activityState.selectedName)
                    .font(.title.weight(.semibold))
                ForEach(Array(activityState.levels), id: \.id) { level in
                    Button {
                        Task { await select(level.id) }
                    } label: {
                        Text(verbatim: level.name)
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.bordered)
                    .tint(activityGreen)
                    .accessibilityIdentifier(levelIdentifier(level.name))
                }
                TextField(String(localized: "activity_minutes"), text: $typed)
                    .keyboardType(.numberPad)
                    .textFieldStyle(.roundedBorder)
                    .accessibilityIdentifier("activityDuration")
                actionButton(title: "activity_log", identifier: "activityLog") {
                    await log()
                }
            }
            .padding(24)
        }
    }

    private func open(_ activityId: Int64) async {
        try? await store.apply(intent: ActivityIntentOpenActivity(activityId: activityId))
        activityState = store.state.value
        if store.state.value.selectedActivityId != 0 {
            typed = ""
            path.append(ActivityPage.log)
        }
    }

    private func select(_ levelId: Int64) async {
        try? await store.apply(intent: ActivityIntentSelectLevel(levelId: levelId))
        activityState = store.state.value
    }

    private func log() async {
        let minutes = Int32(typed) ?? 0
        try? await store.apply(intent: ActivityIntentLog(minutes: minutes))
        activityState = store.state.value
        if activityState.selectedActivityId == 0 {
            typed = ""
            path = NavigationPath()
        }
    }

    private func closeLog() async {
        try? await store.apply(intent: ActivityIntentCloseActivity())
        activityState = store.state.value
        typed = ""
        pop()
    }

    private func pop() {
        if !path.isEmpty {
            path.removeLast()
        }
    }

    private func actionButton(
        title: LocalizedStringKey,
        identifier: String,
        action: @escaping () async -> Void,
    ) -> some View {
        Button {
            Task { await action() }
        } label: {
            Text(title).frame(maxWidth: .infinity)
        }
        .buttonStyle(.borderedProminent)
        .tint(activityGreen)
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
        .tint(activityGreen)
        .accessibilityIdentifier(identifier)
    }
}

private func levelIdentifier(_ name: String) -> String {
    guard let first = name.first else {
        return "activityLevel"
    }
    return "activityLevel\(first.uppercased())\(name.dropFirst())"
}
