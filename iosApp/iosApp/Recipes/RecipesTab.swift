import SwiftUI
import SharedLogic

// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// Copy: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Forkue: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
// The lines are already on the store. This file does not call Forkue and does not keep cooking steps.

private let recipePreviewCount = 8
private let recipeGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)

private enum RecipePage: Hashable {
    case all
    case detail(String)
}

struct RecipesTab: View {
    @State private var recipes: HeldStore<RecipeStore, RecipeState>
    @State private var bookmarks: HeldStore<BookmarkStore, BookmarkState>
    @State private var path = NavigationPath()
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var recipeStore: RecipeStore { recipes.store }
    private var bookmarkStore: BookmarkStore { bookmarks.store }
    private var recipeState: RecipeState {
        get { recipes.state }
        nonmutating set { recipes.state = newValue }
    }
    private var bookmarkState: BookmarkState { bookmarks.state }

    init(databases: InstalledDatabases) {
        let local = ProcessInfo.processInfo.arguments.contains("-RecipesLocal")
        let http = local
            ? LocalForkueClientKt.localForkueClient()
            : MealHttpClientKt.mealHttpClient(engine: IosEngineKt.iosHttpEngine())
        let base = local ? RecipeModelsKt.localForkueBaseUrl : RecipeModelsKt.forkueBaseUrl
        let recipeStore = RecipeStore(baseUrl: base, http: http)
        let bookmarkStore = BookmarkStore(
            bookmarks: SqlDelightBookmarkRepository(user: databases.user),
            recipes: recipeStore,
            clock: SystemClockKt.systemClock(),
        )
        _recipes = State(initialValue: HeldStore(store: recipeStore, state: recipeStore.state.value))
        _bookmarks = State(initialValue: HeldStore(store: bookmarkStore, state: bookmarkStore.state.value))
    }

    var body: some View {
        NavigationStack(path: $path) {
            listPage
                .navigationDestination(for: RecipePage.self) { page in
                    switch page {
                    case .all:
                        allPage
                    case .detail(let id):
                        detailPage(id: id)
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
            try? await recipeStore.apply(intent: RecipeIntentLoadList())
            recipeState = recipeStore.state.value
            recipes.collect(recipeStore.state)
        }
        .task {
            bookmarks.collect(bookmarkStore.state)
        }
    }

    private var listPage: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text("home_place_recipes")
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("homePlacePageRecipes")
                savedTitles
                ForEach(preview, id: \.id) { recipe in
                    recipeRow(recipe, titleIdentifier: "recipe-row-\(recipe.id)")
                }
                Button {
                    path.append(RecipePage.all)
                } label: {
                    Text("recipes_see_all").frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .tint(recipeGreen)
                .accessibilityIdentifier("recipe-see-all")
            }
            .padding(24)
        }
    }

    private var allPage: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                backButton { pop() }
                Text("recipes_see_all")
                    .font(.title.weight(.semibold))
                ForEach(allRecipes, id: \.id) { recipe in
                    Text(verbatim: recipe.title)
                        .font(.title2.weight(.semibold))
                        .accessibilityIdentifier("recipe-all-\(recipe.id)")
                    openButton(recipe)
                }
            }
            .padding(24)
        }
    }

    private func detailPage(id: String) -> some View {
        let card = recipeState.card?.id == id ? recipeState.card : nil
        let saved = bookmarkState.opened?.id == id ? bookmarkState.opened : nil
        let listed = allRecipes.first { recipe in recipe.id == id }
        let title = saved?.title ?? card?.title ?? listed?.title ?? ""
        let stub = saved != nil && saved?.calories == nil
        return ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                backButton { pop() }
                Text(verbatim: title)
                    .font(.title.weight(.semibold))
                    .accessibilityIdentifier("recipe-detail-title")
                if let savedTitle = saved?.title {
                    Text(verbatim: savedTitle)
                        .font(.title2.weight(.semibold))
                        .accessibilityIdentifier("recipe-saved-title")
                }
                if stub == false, let calories = saved?.calories?.int32Value {
                    cardLines(
                        calories: calories,
                        caloriesIdentifier: "recipe-saved-calories",
                        ingredients: Array(saved?.ingredients ?? []),
                        diet: Array(saved?.dietType ?? []),
                    )
                } else if stub == false, let card {
                    cardLines(
                        calories: Int32(card.calories),
                        caloriesIdentifier: "recipe-calories",
                        ingredients: Array(card.ingredients),
                        diet: Array(card.diet),
                    )
                }
                if let card {
                    Text("recipes_credit")
                        .foregroundStyle(.secondary)
                        .accessibilityIdentifier("recipe-credit")
                    Text(verbatim: card.url)
                        .foregroundStyle(recipeGreen)
                        .accessibilityIdentifier("recipe-url")
                }
                Button {
                    bookmark(id: id, listedTitle: listed?.title, cardTitle: card?.title)
                } label: {
                    Text("recipes_bookmark").frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .tint(recipeGreen)
                .accessibilityIdentifier("recipe-bookmark")
            }
            .padding(24)
        }
    }

    private var savedTitles: some View {
        let rows = Array(bookmarkState.bookmarks)
        return ForEach(Array(rows.enumerated()), id: \.offset) { _, saved in
            if let title = saved.title {
                Text(verbatim: title)
                    .font(.title2.weight(.semibold))
                    .accessibilityIdentifier("recipe-saved-title")
            }
        }
    }

    private var preview: [RecipeSummary] {
        Array(allRecipes.prefix(recipePreviewCount))
    }

    private var allRecipes: [RecipeSummary] {
        Array(recipeState.recipes)
    }

    private func recipeRow(_ recipe: RecipeSummary, titleIdentifier: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(verbatim: recipe.title)
                .font(.title2.weight(.semibold))
                .accessibilityIdentifier(titleIdentifier)
            Text(verbatim: "\(recipe.minutes)")
                .foregroundStyle(.secondary)
                .accessibilityIdentifier("recipe-minutes-\(recipe.id)")
            if let image = recipe.imageUrl {
                Text(verbatim: image)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("recipe-image-\(recipe.id)")
            }
            openButton(recipe)
        }
    }

    private func openButton(_ recipe: RecipeSummary) -> some View {
        Button {
            open(recipe.id)
        } label: {
            Text("recipes_open").frame(maxWidth: .infinity)
        }
        .buttonStyle(.bordered)
        .tint(recipeGreen)
        .accessibilityIdentifier("recipe-open-\(recipe.id)")
    }

    private func backButton(action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text("recipes_back").frame(maxWidth: .infinity)
        }
        .buttonStyle(.bordered)
        .tint(recipeGreen)
        .accessibilityIdentifier("recipe-back")
    }

    private func cardLines(
        calories: Int32,
        caloriesIdentifier: String,
        ingredients: [String],
        diet: [String],
    ) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(verbatim: "\(calories)")
                .font(.title2.weight(.semibold))
                .accessibilityIdentifier(caloriesIdentifier)
            ForEach(Array(ingredients.enumerated()), id: \.offset) { _, ingredient in
                Text(verbatim: ingredient)
                    .accessibilityIdentifier("recipe-ingredient")
            }
            ForEach(Array(diet.enumerated()), id: \.offset) { _, label in
                Text(verbatim: label)
                    .accessibilityIdentifier("recipe-diet")
            }
        }
    }

    private func open(_ id: String) {
        path.append(RecipePage.detail(id))
        Task {
            try? await recipeStore.apply(intent: RecipeIntentLoadCard(id: id))
            recipeState = recipeStore.state.value
        }
    }

    private func pop() {
        if !path.isEmpty {
            path.removeLast()
        }
    }

    private func bookmark(id: String, listedTitle: String?, cardTitle: String?) {
        let title = listedTitle ?? cardTitle
        Task {
            try? await bookmarkStore.apply(intent: BookmarkIntentBookmark(id: id, title: title))
        }
    }
}
