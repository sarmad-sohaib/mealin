import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The totals on screen are the fields already on WaterState.

struct WaterScreen: View {
    private let store: WaterStore
    private let onOpen: (String) -> Void
    @State private var state: WaterState
    @State private var recordedIntent = ""

    init(
        store: WaterStore,
        onOpen: @escaping (String) -> Void = { _ in },
    ) {
        self.store = store
        self.onOpen = onOpen
        _state = State(initialValue: store.state.value)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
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
                    containerButton(container)
                }
                Button {
                    Task {
                        await send(WaterIntentLogWater())
                    }
                } label: {
                    Text("water_log")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .accessibilityIdentifier("waterLog")
                openButton("Onboarding", "onboarding", "waterOpenOnboarding")
                openButton("Food", "food", "waterOpenFood")
                openButton("Bookmarks", "bookmarks", "waterOpenBookmarks")
                Text(recordedIntent)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("waterRecordedIntent")
            }
            .padding()
            .accessibilityElement(children: .contain)
        }
        .navigationTitle("water_title")
        .task {
            for await next in store.state {
                state = next
            }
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
                .font(.title)
                .accessibilityIdentifier(identifier)
        }
    }

    private func containerButton(_ container: WaterContainer_) -> some View {
        Button {
            Task {
                await send(WaterIntentSelectContainer(containerId: container.id))
            }
        } label: {
            HStack {
                Text(container.name)
                Spacer()
                Text(millilitresText(container.millilitres))
                if container.id == state.selectedContainerId {
                    Text("water_selected")
                }
            }
        }
        .accessibilityIdentifier("waterContainer.\(container.id)")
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
