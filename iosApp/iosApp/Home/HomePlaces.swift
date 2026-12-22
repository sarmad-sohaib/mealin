import SwiftUI

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// One place is visible. The five places stay on the system TabView.
// Each place keeps its own NavigationStack.
// Back stack: docs/decisions/2026-12-15-official-navigation-owns-the-back-stack.md
// Tab Back: docs/decisions/2026-12-22-bottom-bar-back-and-tab-stacks.md
// Today, Activities, Add, and Progress are passed in. This file does not read a calorie budget.

private let placeGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)

private enum HomePlace: Hashable {
    case today
    case activities
    case add
    case recipes
    case progress
}

struct HomePlaces<
    TodayContent: View,
    ActivitiesContent: View,
    AddContent: View,
    RecipesContent: View,
    ProgressContent: View,
>: View {
    private let today: (_ openAdd: @escaping () -> Void) -> TodayContent
    private let activities: () -> ActivitiesContent
    private let add: () -> AddContent
    private let recipes: () -> RecipesContent
    private let progress: () -> ProgressContent
    private let onToday: () -> Void
    @State private var place = HomePlace.today
    @State private var todayReset = 0
    @State private var activitiesReset = 0
    @State private var addReset = 0
    @State private var recipesReset = 0
    @State private var progressReset = 0

    init(
        @ViewBuilder today: @escaping (_ openAdd: @escaping () -> Void) -> TodayContent,
        @ViewBuilder activities: @escaping () -> ActivitiesContent,
        @ViewBuilder add: @escaping () -> AddContent,
        @ViewBuilder recipes: @escaping () -> RecipesContent,
        @ViewBuilder progress: @escaping () -> ProgressContent,
        onToday: @escaping () -> Void,
    ) {
        self.today = today
        self.activities = activities
        self.add = add
        self.recipes = recipes
        self.progress = progress
        self.onToday = onToday
    }

    var body: some View {
        TabView(selection: $place) {
            Tab("home_place_today", systemImage: "sun.max", value: HomePlace.today) {
                today { place = .add }
                    .environment(\.homeTabReset, todayReset)
            }
            Tab("home_place_activities", systemImage: "figure.walk", value: HomePlace.activities) {
                activities()
                    .environment(\.homeTabReset, activitiesReset)
            }
            Tab("home_place_add", systemImage: "plus.circle.fill", value: HomePlace.add) {
                add()
                    .environment(\.homeTabReset, addReset)
            }
            Tab("home_place_recipes", systemImage: "book", value: HomePlace.recipes) {
                recipes()
                    .environment(\.homeTabReset, recipesReset)
            }
            Tab("home_place_progress", systemImage: "chart.line.uptrend.xyaxis", value: HomePlace.progress) {
                progress()
                    .environment(\.homeTabReset, progressReset)
            }
        }
        .tint(placeGreen)
        .background(TabBarReselectHook(onReselect: popSelectedTabToRoot))
        .onChange(of: place) { _, newPlace in
            if newPlace == .today {
                onToday()
            }
        }
    }

    private func popSelectedTabToRoot() {
        switch place {
        case .today:
            todayReset += 1
        case .activities:
            activitiesReset += 1
        case .add:
            addReset += 1
        case .recipes:
            recipesReset += 1
        case .progress:
            progressReset += 1
        }
    }
}
