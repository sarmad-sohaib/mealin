import SwiftUI
import SharedLogic

private enum MealRoute {
    case onboarding
    case food
    case recipes
}

struct MealNav: View {
    private let store: WaterStore

    init(store: WaterStore) {
        self.store = store
    }

    var body: some View {
        switch selectedRoute {
        case .onboarding:
            OnboardingRoute()
        case .food:
            FoodRoute()
        case .recipes:
            RecipeRoute()
        case nil:
            NavigationStack {
                WaterScreen(store: store)
            }
        }
    }

    private var selectedRoute: MealRoute? {
        let arguments = ProcessInfo.processInfo.arguments
        if arguments.contains("-OnboardingFixture") {
            return .onboarding
        }
        if arguments.contains("-FoodFixture") {
            return .food
        }
        if arguments.contains("-RecipeFixture") {
            return .recipes
        }
        return nil
    }
}

private struct OnboardingRoute: View {
    @State private var store = makeOnboardingStore()

    var body: some View {
        NavigationStack {
            OnboardingScreen(store: store)
        }
    }
}

private struct FoodRoute: View {
    @State private var store = makeFoodLogStore()

    var body: some View {
        NavigationStack {
            FoodLogScreen(store: store)
        }
    }
}

private struct RecipeRoute: View {
    @State private var store = makeRecipeStore()

    var body: some View {
        NavigationStack {
            RecipeScreen(store: store)
        }
    }
}
