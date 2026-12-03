import SwiftUI
import SharedLogic

private enum MealRoute {
    case onboarding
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
        case nil:
            NavigationStack {
                WaterScreen(store: store)
            }
        }
    }

    private var selectedRoute: MealRoute? {
        if ProcessInfo.processInfo.arguments.contains("-OnboardingFixture") {
            return .onboarding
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
