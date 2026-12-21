import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The list title is the summary title. The detail title is the card title.
// The view does not parse JSON.

struct RecipeScreen: View {
    private let keepsFedState: Bool
    @State private var held: HeldStore<RecipeStore, RecipeState>
    @State private var recordedIntent = ""

    private var store: RecipeStore { held.store }
    private var state: RecipeState {
        get { held.state }
        nonmutating set { held.state = newValue }
    }

    init(store: RecipeStore) {
        if ProcessInfo.processInfo.arguments.contains("-RecipeFixture") {
            keepsFedState = true
            _held = State(initialValue: HeldStore(store: store, state: fedRecipeState()))
        } else {
            keepsFedState = false
            _held = State(initialValue: HeldStore(store: store, state: store.state.value))
        }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                ForEach(Array(state.recipes), id: \.id) { recipe in
                    Text(recipe.title)
                        .font(.title2)
                        .accessibilityIdentifier("recipeListTitle")
                }
                if let card = state.card {
                    Text(card.title)
                        .font(.title2)
                        .accessibilityIdentifier("recipeDetailTitle")
                }
                Button {
                    let intent = RecipeIntentLoadList()
                    recordedIntent = recorded(intent)
                    Task {
                        await send(intent)
                    }
                } label: {
                    Text("recipes_load_list")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .accessibilityIdentifier("recipeLoadList")
                Button {
                    let intent = detailIntent()
                    recordedIntent = recorded(intent)
                    Task {
                        await send(intent)
                    }
                } label: {
                    Text("recipes_load_detail")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .accessibilityIdentifier("recipeLoadDetail")
                Text(recordedIntent)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("recipeRecordedIntent")
            }
            .padding()
            .accessibilityElement(children: .contain)
        }
        .navigationTitle("recipes_title")
        .task {
            if keepsFedState {
                return
            }
            held.collect(store.state)
        }
    }

    private func detailIntent() -> RecipeIntentLoadCard {
        let recipes = Array(state.recipes)
        return RecipeIntentLoadCard(id: recipes.first?.id ?? "15-minute-garlic-shrimp-linguine")
    }

    private func send(_ intent: RecipeIntent) async {
        recordedIntent = recorded(intent)
        do {
            try await store.apply(intent: intent)
        } catch {
            recordedIntent = recorded(intent)
        }
    }

    private func recorded(_ intent: RecipeIntent) -> String {
        switch onEnum(of: intent) {
        case .loadList:
            return "LoadList"
        case .loadCard:
            return "LoadCard"
        }
    }
}
