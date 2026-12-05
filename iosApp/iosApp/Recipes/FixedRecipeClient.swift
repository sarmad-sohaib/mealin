import Foundation
import SharedLogic

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The screen shows RecipeState. Nothing here parses JSON or reads a recipe table.
// These values are the decoded oat fixture from RecipeStoreTest.

func makeRecipeStore() -> RecipeStore {
    RecipeStore(
        baseUrl: "https://example.test",
        http: MealHttpClientKt.mealHttpClient(engine: IosEngineKt.iosHttpEngine()),
    )
}

func fedRecipeState() -> RecipeState {
    RecipeState(
        list: oatPage(),
        filters: oatFilters(),
        detail: oatDetail(),
        error: nil,
    )
}

private func oatPage() -> RecipePage {
    RecipePage(
        totalRows: 1,
        page: 1,
        resultsPerPage: 10,
        recipes: [
            RecipeSummary(
                id: 42,
                title: "Oat bowl",
                time: 15,
                calories: 320.5,
                imageUrl: "https://example.test/oat.jpg",
            ),
        ],
    )
}

private func oatFilters() -> RecipeFilters {
    RecipeFilters(
        categories: ["Breakfast", "Soup"],
        dietTypes: ["Vegetarian", "Vegan"],
        countries: [
            "IT": "Italy",
            "PK": "Pakistan",
        ],
        timeRange: [KotlinInt(int: 0), KotlinInt(int: 1470)],
        caloriesRange: [KotlinInt(int: 0), KotlinInt(int: 9999)],
    )
}

private func oatDetail() -> RecipeDetail {
    RecipeDetail(
        id: 42,
        title: "Oat bowl",
        category: "Breakfast",
        time: 15,
        procedures: ["Boil", "Stir"],
        notes: ["Serve warm"],
        dietType: ["Vegetarian"],
        ingredients: ["Oats", "Milk"],
        servingSize: "1 bowl",
        servingsPerRecipe: "2",
        calories: 320,
        caloriesFromFat: 40,
        totalFat: 6,
        saturatedFat: 1,
        cholesterol: 5,
        sodium: 80,
        totalCarbohydrates: 54,
        dietaryFiber: 8,
        sugars: 12,
        protein: 14,
        vitaminA: 2,
        vitaminC: 0,
        calcium: 110,
        iron: 3,
        countries: ["Pakistan"],
        difficulty: 1,
        imageUrl: "https://example.test/oat.jpg",
    )
}
