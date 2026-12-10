import SwiftUI

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// One place is visible. The tab bar is the system bar.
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
    ProgressContent: View,
>: View {
    private let today: (_ openAdd: @escaping () -> Void) -> TodayContent
    private let activities: () -> ActivitiesContent
    private let add: () -> AddContent
    private let progress: () -> ProgressContent
    private let onToday: () -> Void
    @State private var place = HomePlace.today

    init(
        @ViewBuilder today: @escaping (_ openAdd: @escaping () -> Void) -> TodayContent,
        @ViewBuilder activities: @escaping () -> ActivitiesContent,
        @ViewBuilder add: @escaping () -> AddContent,
        @ViewBuilder progress: @escaping () -> ProgressContent,
        onToday: @escaping () -> Void,
    ) {
        self.today = today
        self.activities = activities
        self.add = add
        self.progress = progress
        self.onToday = onToday
    }

    var body: some View {
        TabView(selection: $place) {
            Tab("home_place_today", systemImage: "sun.max", value: HomePlace.today) {
                today { place = .add }
            }
            Tab("home_place_activities", systemImage: "figure.walk", value: HomePlace.activities) {
                activities()
            }
            Tab("home_place_add", systemImage: "plus.circle.fill", value: HomePlace.add) {
                add()
            }
            Tab("home_place_recipes", systemImage: "book", value: HomePlace.recipes) {
                placePage(key: "home_place_recipes", identifier: "homePlacePageRecipes")
            }
            Tab("home_place_progress", systemImage: "chart.line.uptrend.xyaxis", value: HomePlace.progress) {
                progress()
            }
        }
        .tint(placeGreen)
        .onChange(of: place) { _, newPlace in
            if newPlace == .today {
                onToday()
            }
        }
    }

    private func placePage(key: LocalizedStringKey, identifier: String) -> some View {
        Text(key)
            .font(.largeTitle.weight(.semibold))
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .accessibilityIdentifier(identifier)
    }
}
