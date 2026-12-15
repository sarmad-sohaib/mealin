import SwiftUI
import SharedLogic

private enum MealRoute: Hashable {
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
    @State private var root: MealRoute?
    @State private var path = NavigationPath()

    init(store: WaterStore, databases: InstalledDatabases, io: Kotlinx_coroutines_coreCoroutineDispatcher) {
        self.store = store
        self.databases = databases
        self.io = io
        _root = State(initialValue: MealNav.argumentRoute())
    }

    var body: some View {
        if let root {
            NavigationStack(path: $path) {
                screen(root)
                    .navigationDestination(for: MealRoute.self) { route in
                        screen(route)
                    }
            }
        } else {
            StartRoute(databases: databases, io: io)
        }
    }

    @ViewBuilder
    private func screen(_ route: MealRoute) -> some View {
        switch route {
        case .water:
            WaterScreen(store: store, path: $path, onOpen: { name in
                if let next = self.route(named: name) {
                    path.append(next)
                }
            })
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
        OnboardingScreen(store: store)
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
        FoodLogScreen(store: store)
    }
}

private struct RecipeRoute: View {
    @State private var store = makeRecipeStore()

    var body: some View {
        RecipeScreen(store: store)
    }
}

private struct HomeRoute: View {
    @State private var store = makeHomeStore()

    var body: some View {
        HomeScreen(store: store)
    }
}

private struct SettingsRoute: View {
    @State private var store = makeSettingsStore()

    var body: some View {
        SettingsScreen(store: store)
    }
}

private struct BookmarkRoute: View {
    @State private var store = makeBookmarkStore()

    var body: some View {
        BookmarkScreen(store: store)
    }
}

private struct CameraRoute: View {
    @State private var store = makeCameraStore()

    var body: some View {
        CameraScreen(store: store)
    }
}
