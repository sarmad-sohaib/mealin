import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Pattern: docs/examples/ios-log-water.md
// The list title is the summary title. The detail title is the detail title.
// The filter line is a category already on RecipeFilters. The view does not parse JSON.

struct RecipeScreen: View {
    private let store: RecipeStore
    private let keepsFedState: Bool
    @State private var state: RecipeState
    @State private var recordedIntent = ""
    @State private var query = ""

    init(store: RecipeStore) {
        self.store = store
        if ProcessInfo.processInfo.arguments.contains("-RecipeFixture") {
            keepsFedState = true
            _state = State(initialValue: fedRecipeState())
        } else {
            keepsFedState = false
            _state = State(initialValue: store.state.value)
        }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                TextField("recipes_query", text: $query)
                    .textFieldStyle(.roundedBorder)
                    .accessibilityIdentifier("recipeQuery")
                if let page = state.list {
                    ForEach(Array(page.recipes), id: \.id) { recipe in
                        Text(recipe.title)
                            .font(.title2)
                            .accessibilityIdentifier("recipeListTitle")
                    }
                }
                if let filters = state.filters {
                    filterChoices(filters)
                }
                if let detail = state.detail {
                    Text(detail.title)
                        .font(.title2)
                        .accessibilityIdentifier("recipeDetailTitle")
                }
                Button {
                    let intent = listIntent()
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
                    let intent = RecipeIntentLoadFilters()
                    recordedIntent = recorded(intent)
                    Task {
                        await send(intent)
                    }
                } label: {
                    Text("recipes_load_filters")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .accessibilityIdentifier("recipeLoadFilters")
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
            for await next in store.state {
                state = next
            }
        }
    }

    private func filterChoices(_ filters: RecipeFilters) -> some View {
        let categories = Array(filters.categories)
        return ForEach(Array(categories.enumerated()), id: \.offset) { index, category in
            Text(category)
                .accessibilityIdentifier(index == 0 ? "recipeFilter" : "recipeFilter.\(index)")
        }
    }

    private func listIntent() -> RecipeIntentLoadList {
        let text = query.trimmingCharacters(in: .whitespacesAndNewlines)
        return RecipeIntentLoadList(
            query: RecipeQuery(
                query: text.isEmpty ? nil : text,
                categories: [],
                countries: [],
                dietTypes: [],
                caloriesMin: nil,
                caloriesMax: nil,
                timeMin: nil,
                timeMax: nil,
                page: 1,
                resultsPerPage: 10,
            ),
        )
    }

    private func detailIntent() -> RecipeIntentLoadDetail {
        let recipes = Array(state.list?.recipes ?? [])
        return RecipeIntentLoadDetail(id: recipes.first?.id ?? 42)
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
        case .loadList(_):
            return "LoadList"
        case .loadFilters:
            return "LoadFilters"
        case .loadDetail(_):
            return "LoadDetail"
        }
    }
}
