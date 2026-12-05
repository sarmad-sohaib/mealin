import SwiftUI
import SharedLogic

private enum MealRoute {
    case onboarding
    case food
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
