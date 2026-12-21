import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// Pattern: docs/examples/ios-log-water.md
// The numbers are eaten, burned, remaining, the meal totals, and waterMillilitres.
// The view does not subtract calories and does not show macro gram budgets.
// Meal shortcuts record the strings HomeFragment.navigateToMealDetails passes:
// breakfast, lunch, dinner, and snack.

struct HomeScreen: View {
    private let keepsFedState: Bool
    @State private var held: HeldStore<HomeDayStore, HomeDayState>
    @State private var recordedIntent = ""

    private var store: HomeDayStore { held.store }
    private var state: HomeDayState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    init(store: HomeDayStore) {
        if ProcessInfo.processInfo.arguments.contains("-HomeFixture") {
            keepsFedState = true
            _held = State(initialValue: HeldStore(store: store, state: fedHomeState()))
        } else {
            keepsFedState = false
            _held = State(initialValue: HeldStore(store: store, state: store.state.value))
        }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                total(title: "home_eaten", identifier: "homeEaten", value: state.eaten)
                total(title: "home_burned", identifier: "homeBurned", value: state.burned)
                total(title: "home_remaining", identifier: "homeRemaining", value: state.remaining)
                mealShortcut(
                    title: "home_breakfast",
                    valueIdentifier: "homeBreakfast",
                    buttonIdentifier: "homeMeal.breakfast",
                    value: state.breakfast,
                    mealType: "breakfast",
                )
                mealShortcut(
                    title: "home_lunch",
                    valueIdentifier: "homeLunch",
                    buttonIdentifier: "homeMeal.lunch",
                    value: state.lunch,
                    mealType: "lunch",
                )
                mealShortcut(
                    title: "home_dinner",
                    valueIdentifier: "homeDinner",
                    buttonIdentifier: "homeMeal.dinner",
                    value: state.dinner,
                    mealType: "dinner",
                )
                mealShortcut(
                    title: "home_snacks",
                    valueIdentifier: "homeSnacks",
                    buttonIdentifier: "homeMeal.snack",
                    value: state.snacks,
                    mealType: "snack",
                )
                total(title: "home_water", identifier: "homeWater", value: state.waterMillilitres)
                Button {
                    let intent = HomeDayIntentShowDay(date: state.date)
                    recordedIntent = recorded(intent)
                    Task {
                        await send(intent)
                    }
                } label: {
                    Text("home_show_day")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .accessibilityIdentifier("homeShowDay")
                Text(recordedIntent)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("homeRecordedIntent")
            }
            .padding()
            .accessibilityElement(children: .contain)
        }
        .navigationTitle("home_title")
        .task {
            if keepsFedState {
                return
            }
            held.collect(store.state)
        }
    }

    private func total(title: LocalizedStringKey, identifier: String, value: Int32) -> some View {
        HStack {
            Text(title)
                .font(.subheadline)
                .foregroundStyle(.secondary)
            Spacer()
            Text(verbatim: countText(value))
                .font(.title2)
                .accessibilityIdentifier(identifier)
        }
    }

    private func mealShortcut(
        title: LocalizedStringKey,
        valueIdentifier: String,
        buttonIdentifier: String,
        value: Int32,
        mealType: String,
    ) -> some View {
        HStack {
            Text(title)
                .font(.subheadline)
                .foregroundStyle(.secondary)
            Spacer()
            Text(verbatim: countText(value))
                .font(.title3)
                .accessibilityIdentifier(valueIdentifier)
            Button {
                recordedIntent = mealType
            } label: {
                Text(title)
            }
            .buttonStyle(.bordered)
            .accessibilityIdentifier(buttonIdentifier)
        }
    }

    private func send(_ intent: HomeDayIntent) async {
        recordedIntent = recorded(intent)
        do {
            try await store.apply(intent: intent)
        } catch {
            recordedIntent = recorded(intent)
        }
    }

    private func recorded(_ intent: HomeDayIntent) -> String {
        switch onEnum(of: intent) {
        case .showDay(_):
            return "ShowDay"
        }
    }

    private func countText(_ value: Int32) -> String {
        String(value)
    }
}
