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
    private let clock: KotlinClock
    @State private var root: MealRoute?
    @State private var path = NavigationPath()

    init(
        store: WaterStore,
        databases: InstalledDatabases,
        io: Kotlinx_coroutines_coreCoroutineDispatcher,
        clock: KotlinClock,
    ) {
        self.store = store
        self.databases = databases
        self.io = io
        self.clock = clock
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
            StartRoute(databases: databases, io: io, clock: clock)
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
            OnboardingRoute(clock: clock)
        case .food:
            FoodRoute(databases: databases, clock: clock)
        case .recipes:
            RecipeRoute()
        case .home:
            HomeRoute(clock: clock)
        case .settings:
            SettingsRoute()
        case .bookmarks:
            BookmarkRoute(clock: clock)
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
    @State private var held: HeldStore<OnboardingStore, OnboardingState>

    init(clock: KotlinClock) {
        let store = makeOnboardingStore(clock: clock)
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        OnboardingScreen(store: held.store)
    }
}

private struct FoodRoute: View {
    let databases: InstalledDatabases
    @State private var held: HeldStore<FoodLogStore, FoodLogState>

    init(databases: InstalledDatabases, clock: KotlinClock) {
        self.databases = databases
        let store = makeFoodLogStore(databases: databases, clock: clock)
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        FoodLogScreen(store: held.store)
    }
}

private struct RecipeRoute: View {
    @State private var held: HeldStore<RecipeStore, RecipeState>

    init() {
        let store = makeRecipeStore()
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        RecipeScreen(store: held.store)
    }
}

private struct HomeRoute: View {
    @State private var held: HeldStore<HomeDayStore, HomeDayState>

    init(clock: KotlinClock) {
        let store = makeHomeStore(clock: clock)
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        HomeScreen(store: held.store)
    }
}

private struct SettingsRoute: View {
    @State private var held: HeldStore<SettingsStore, SettingsState>

    init() {
        let store = makeSettingsStore()
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        SettingsScreen(store: held.store)
    }
}

private struct BookmarkRoute: View {
    @State private var held: HeldStore<BookmarkStore, BookmarkState>

    init(clock: KotlinClock) {
        let store = makeBookmarkStore(clock: clock)
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        BookmarkScreen(store: held.store)
    }
}

private struct CameraRoute: View {
    @State private var held: HeldStore<CameraStore, CameraState>

    init() {
        let store = makeCameraStore()
        _held = State(initialValue: HeldStore(store: store, state: store.state.value))
    }

    var body: some View {
        CameraScreen(store: held.store)
    }
}
