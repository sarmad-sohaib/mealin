import SwiftUI
import SharedLogic

private enum MealRoute {
    case water
    case onboarding
    case food
    case recipes
    case home
    case settings
    case bookmarks
    case camera
}

struct MealNav: View {
    private let store: WaterStore
    private let databases: InstalledDatabases
    private let io: Kotlinx_coroutines_coreCoroutineDispatcher
    @State private var opened: MealRoute?

    init(store: WaterStore, databases: InstalledDatabases, io: Kotlinx_coroutines_coreCoroutineDispatcher) {
        self.store = store
        self.databases = databases
        self.io = io
        _opened = State(initialValue: MealNav.argumentRoute())
    }

    var body: some View {
        switch opened {
        case .water:
            NavigationStack {
                WaterScreen(store: store) { name in
                    opened = route(named: name)
                }
            }
        case .onboarding:
            OnboardingRoute()
        case .food:
            FoodRoute(databases: databases)
        case .recipes:
            RecipeRoute()
        case .home:
            HomeRoute()
        case .settings:
            SettingsRoute()
        case .bookmarks:
            BookmarkRoute()
        case .camera:
            CameraRoute()
        case nil:
            StartRoute(databases: databases, io: io)
        }
    }

    private func route(named name: String) -> MealRoute? {
        switch name {
        case "onboarding":
            return .onboarding
        case "food":
            return .food
        case "bookmarks":
            return .bookmarks
        default:
            return nil
        }
    }

    private static func argumentRoute() -> MealRoute? {
        let arguments = ProcessInfo.processInfo.arguments
        if arguments.contains("-WaterFixture") || arguments.contains("-OpenWater") {
            return .water
        }
        if arguments.contains("-OnboardingFixture") {
            return .onboarding
        }
        if arguments.contains("-FoodFixture") {
            return .food
        }
        if arguments.contains("-RecipeFixture") {
            return .recipes
        }
        if arguments.contains("-HomeFixture") {
            return .home
        }
        if arguments.contains("-SettingsFixture") {
            return .settings
        }
        if arguments.contains("-BookmarkFixture") {
            return .bookmarks
        }
        if arguments.contains("-CameraFixture") {
            return .camera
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
    let databases: InstalledDatabases
    @State private var store: FoodLogStore

    init(databases: InstalledDatabases) {
        self.databases = databases
        _store = State(initialValue: makeFoodLogStore(databases: databases))
    }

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

private struct HomeRoute: View {
    @State private var store = makeHomeStore()

    var body: some View {
        NavigationStack {
            HomeScreen(store: store)
        }
    }
}

private struct SettingsRoute: View {
    @State private var store = makeSettingsStore()

    var body: some View {
        NavigationStack {
            SettingsScreen(store: store)
        }
    }
}

private struct BookmarkRoute: View {
    @State private var store = makeBookmarkStore()

    var body: some View {
        NavigationStack {
            BookmarkScreen(store: store)
        }
    }
}

private struct CameraRoute: View {
    @State private var store = makeCameraStore()

    var body: some View {
        NavigationStack {
            CameraScreen(store: store)
        }
    }
}
