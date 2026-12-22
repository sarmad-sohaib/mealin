import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Pattern: docs/examples/ios-log-water.md
// Calories: docs/decisions/2026-12-05-ios-food-screen-shows-logged-calories.md
// The name is the hit name. The calorie line is logged.calories.

struct FoodLogScreen: View {
    private let keepsFedState: Bool
    @State private var held: HeldStore<FoodLogStore, FoodLogState>
    @State private var recordedIntent = ""
    @State private var query = ""

    private var store: FoodLogStore { held.store }
    private var state: FoodLogState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    init(store: FoodLogStore) {
        if ProcessInfo.processInfo.arguments.contains("-FoodFixture") {
            keepsFedState = true
            _held = State(initialValue: HeldStore(store: store, state: fedFoodLogState()))
        } else {
            keepsFedState = false
            _held = State(initialValue: HeldStore(store: store, state: store.state.value))
        }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                TextField("food_query", text: $query)
                    .textFieldStyle(.roundedBorder)
                    .accessibilityIdentifier("foodQuery")
                Button {
                    let intent = searchIntent()
                    recordedIntent = recorded(intent)
                    Task {
                        await send(intent)
                    }
                } label: {
                    Text("food_search")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .accessibilityIdentifier("foodSearch")
                ForEach(Array(state.results), id: \.id) { hit in
                    Text(hit.name)
                        .font(.title2)
                        .accessibilityIdentifier("foodName")
                }
                if let logged = state.logged {
                    Text(caloriesText(logged.calories))
                        .font(.title)
                        .accessibilityIdentifier("foodCalories")
                }
                Button {
                    let intent = logIntent()
                    recordedIntent = recorded(intent)
                    Task {
                        await send(intent)
                    }
                } label: {
                    Text("food_log")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .accessibilityIdentifier("foodLog")
                Text(recordedIntent)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("foodRecordedIntent")
            }
            .padding()
            .accessibilityElement(children: .contain)
        }
        .navigationTitle("food_title")
        .task {
            if keepsFedState {
                return
            }
            held.collect(store.state)
        }
    }

    private func searchIntent() -> FoodLogIntentSearch {
        FoodLogIntentSearch(query: query, offset: 0, limit: 10)
    }

    private func logIntent() -> FoodLogIntentLogMeal {
        let hits = Array(state.results)
        let logged = state.logged
        return FoodLogIntentLogMeal(
            mealType: "Breakfast",
            foodId: hits.first?.id ?? 2,
            servingId: logged?.servingId ?? 3,
            quantity: logged?.quantity ?? 1,
        )
    }

    private func send(_ intent: FoodLogIntent) async {
        recordedIntent = recorded(intent)
        do {
            try await store.apply(intent: intent)
        } catch {
            recordedIntent = recorded(intent)
        }
    }

    private func recorded(_ intent: FoodLogIntent) -> String {
        switch onEnum(of: intent) {
        case .search(_):
            return "Search"
        case .showFood(_):
            return "ShowFood"
        case .logMeal(_):
            return "LogMeal"
        case .searchOpenFoodFacts(_):
            return "SearchOpenFoodFacts"
        case .pickRemote(_):
            return "PickRemote"
        }
    }

    private func caloriesText(_ calories: Float) -> String {
        String(
            format: String(localized: "food_kcal"),
            locale: Locale(identifier: "en_US_POSIX"),
            Int32(calories),
        )
    }
}
