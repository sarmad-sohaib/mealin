import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Tracker: docs/decisions/2026-12-10-water-tracker-edits-a-container.md
// The totals on screen are the fields already on WaterState.

private let waterGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)
private let waterBright = Color(red: 0x22 / 255.0, green: 0xC5 / 255.0, blue: 0x5E / 255.0)

private enum WaterPage: Hashable {
    case settings
}

struct WaterScreen: View {
    private let onOpen: (String) -> Void
    private let onBack: (() -> Void)?
    private let onClosed: () -> Void
    private let reduceMotion: Bool
    @State private var held: HeldStore<WaterStore, WaterState>
    @State private var recordedIntent = ""
    @State private var editingId: Int64?
    @State private var draft = ""
    @State private var coveringSettings = false
    @Binding var path: NavigationPath

    private var store: WaterStore { held.store }
    private var state: WaterState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    init(
        store: WaterStore,
        path: Binding<NavigationPath>,
        onBack: (() -> Void)? = nil,
        onClosed: @escaping () -> Void = {},
        reduceMotion: Bool = false,
        onOpen: @escaping (String) -> Void = { _ in },
    ) {
        self.onBack = onBack
        self.onClosed = onClosed
        self.reduceMotion = reduceMotion
        self.onOpen = onOpen
        _path = path
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        tracker
            .navigationDestination(for: WaterPage.self) { _ in
                settings
            }
            .onAppear {
                coveringSettings = false
            }
            .onDisappear {
                if !coveringSettings {
                    onClosed()
                }
            }
            .transaction { transaction in
                if reduceMotion {
                    transaction.animation = .easeOut(duration: 0.01)
                }
            }
            .task {
                held.collect(store.state)
            }
    }

    private var tracker: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                if let onBack {
                    backButton(identifier: "todayBack", action: onBack)
                }
                HStack {
                    Text("water_title")
                        .font(.title.weight(.semibold))
                    Spacer()
                    settingsButton
                }
                Text(verbatim: String(state.consumedMillilitres))
                    .font(.system(size: 44, weight: .semibold, design: .rounded))
                    .foregroundStyle(waterBright)
                    .accessibilityIdentifier("todayPageWater")
                total(
                    title: "water_consumed",
                    identifier: "waterConsumed",
                    millilitres: state.consumedMillilitres,
                )
                total(
                    title: "water_goal",
                    identifier: "waterGoal",
                    millilitres: state.goalMillilitres,
                )
                total(
                    title: "water_remaining",
                    identifier: "waterRemaining",
                    millilitres: state.remainingMillilitres,
                )
                ForEach(Array(state.containers), id: \.id) { container in
                    containerRow(container)
                }
                actionButton(title: "water_log", identifier: "waterLog") {
                    await send(WaterIntentLogWater())
                }
                openButton("Onboarding", "onboarding", "waterOpenOnboarding")
                openButton("Food", "food", "waterOpenFood")
                openButton("Bookmarks", "bookmarks", "waterOpenBookmarks")
                Text(recordedIntent)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("waterRecordedIntent")
            }
            .padding(20)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private var settings: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                backButton(identifier: "waterSettingsBack") {
                    editingId = nil
                    draft = ""
                    pop()
                }
                Text("water_settings")
                    .font(.title.weight(.semibold))
                if let editingId, let container = container(id: editingId) {
                    Text(verbatim: container.name)
                        .font(.body.weight(.semibold))
                    TextField(String(localized: "water_size"), text: $draft)
                        .keyboardType(.numberPad)
                        .textFieldStyle(.roundedBorder)
                        .accessibilityIdentifier("waterContainerSize")
                    actionButton(title: "water_save", identifier: "waterSaveContainer") {
                        await save(container)
                    }
                }
                ForEach(Array(state.containers), id: \.id) { container in
                    Button {
                        editingId = container.id
                        draft = ""
                    } label: {
                        Text(verbatim: container.name)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .buttonStyle(.plain)
                    .accessibilityIdentifier("waterEdit.\(container.id)")
                }
            }
            .padding(20)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private var settingsButton: some View {
        Button {
            editingId = nil
            draft = ""
            coveringSettings = true
            path.append(WaterPage.settings)
        } label: {
            Text("water_settings")
        }
        .buttonStyle(.bordered)
        .tint(waterGreen)
        .accessibilityIdentifier("waterSettings")
    }

    private func container(id: Int64) -> WaterContainer_? {
        Array(state.containers).first { container in
            container.id == id
        }
    }

    private func save(_ container: WaterContainer_) async {
        guard let millilitres = Int32(draft), millilitres >= 1 else {
            return
        }
        await send(
            WaterIntentEditContainer(
                containerId: container.id,
                name: container.name,
                millilitres: millilitres,
            ),
        )
        editingId = nil
        draft = ""
        pop()
    }

    private func pop() {
        if !path.isEmpty {
            path.removeLast()
        }
    }

    @ViewBuilder
    private func backButton(identifier: String, action: @escaping () -> Void) -> some View {
        if #available(iOS 26, *) {
            Button(action: action) {
                Text("home_back")
            }
            .buttonStyle(.glassProminent)
            .tint(waterGreen)
            .accessibilityIdentifier(identifier)
        } else {
            Button(action: action) {
                Text("home_back")
            }
            .buttonStyle(.borderedProminent)
            .tint(waterGreen)
            .accessibilityIdentifier(identifier)
        }
    }

    @ViewBuilder
    private func actionButton(
        title: LocalizedStringKey,
        identifier: String,
        action: @escaping () async -> Void,
    ) -> some View {
        if #available(iOS 26, *) {
            Button {
                Task { await action() }
            } label: {
                Text(title)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.glassProminent)
            .tint(waterGreen)
            .accessibilityIdentifier(identifier)
        } else {
            Button {
                Task { await action() }
            } label: {
                Text(title)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(waterGreen)
            .accessibilityIdentifier(identifier)
        }
    }

    private func openButton(_ title: String, _ name: String, _ identifier: String) -> some View {
        Button {
            onOpen(name)
        } label: {
            Text(title)
                .frame(maxWidth: .infinity)
        }
        .buttonStyle(.bordered)
        .accessibilityIdentifier(identifier)
    }

    private func total(title: LocalizedStringKey, identifier: String, millilitres: Int32) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.subheadline)
                .foregroundStyle(.secondary)
            Text(millilitresText(millilitres))
                .font(.title3.weight(.semibold))
                .accessibilityIdentifier(identifier)
        }
    }

    private func containerRow(_ container: WaterContainer_) -> some View {
        HStack(spacing: 12) {
            Button {
                Task {
                    await send(WaterIntentSelectContainer(containerId: container.id))
                }
            } label: {
                HStack {
                    Text(container.name)
                    if container.id == state.selectedContainerId {
                        Text("water_selected")
                    }
                    Spacer()
                }
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("waterContainer.\(container.id)")
            Text(verbatim: String(container.millilitres))
                .font(.body.weight(.semibold))
                .foregroundStyle(waterGreen)
                .accessibilityIdentifier("waterContainerMl.\(container.id)")
        }
        .padding(16)
        .frame(maxWidth: .infinity)
        .waterCard()
        .accessibilityElement(children: .contain)
    }

    private func send(_ intent: WaterIntent) async {
        recordedIntent = recorded(intent)
        do {
            try await store.apply(intent: intent)
        } catch {
            recordedIntent = recorded(intent)
        }
    }

    private func recorded(_ intent: WaterIntent) -> String {
        switch onEnum(of: intent) {
        case .selectContainer(let select):
            return "SelectContainer \(select.containerId)"
        case .logWater:
            return "LogWater"
        case .editContainer(let edit):
            return "EditContainer \(edit.containerId) \(edit.millilitres)"
        }
    }

    private func millilitresText(_ value: Int32) -> String {
        String(
            format: String(localized: "water_millilitres"),
            locale: Locale(identifier: "en_US_POSIX"),
            value,
        )
    }
}

private extension View {
    @ViewBuilder
    func waterCard() -> some View {
        if #available(iOS 26, *) {
            self.glassEffect(.regular, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        } else {
            self.background(Color.white, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        }
    }
}
