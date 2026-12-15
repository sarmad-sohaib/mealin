import Foundation
import SharedLogic

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The screen shows RecipeState. Nothing here parses JSON or reads a recipe table.

func makeRecipeStore() -> RecipeStore {
    RecipeStore(
        baseUrl: "https://example.test",
        http: MealHttpClientKt.mealHttpClient(engine: IosEngineKt.iosHttpEngine()),
    )
}

func fedRecipeState() -> RecipeState {
    RecipeState(
        recipes: [
            RecipeSummary(
                id: "15-minute-garlic-shrimp-linguine",
                title: "Oat bowl",
                minutes: 15,
                imageUrl: "https://example.test/oat.jpg",
            ),
        ],
        card: oatCard(),
        error: nil,
    )
}

private func oatCard() -> RecipeCard {
    RecipeCard(
        id: "15-minute-garlic-shrimp-linguine",
        title: "Oat bowl",
        minutes: 15,
        calories: 320,
        ingredients: ["Oats", "Milk"],
        diet: ["Vegetarian"],
        url: "https://example.test/oat",
        imageUrl: "https://example.test/oat.jpg",
    )
}
