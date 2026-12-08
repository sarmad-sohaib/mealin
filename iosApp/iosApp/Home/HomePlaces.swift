import SwiftUI

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// One place is visible. The tab bar is the system bar.
// The Today content is passed in. This file does not read a calorie budget.

private let placeGreen = Color(red: 0x01 / 255.0, green: 0x49 / 255.0, blue: 0x3E / 255.0)

private enum HomePlace: Hashable {
    case today
    case activities
    case add
    case recipes
    case progress
}

struct HomePlaces<TodayContent: View>: View {
    @ViewBuilder var today: () -> TodayContent
    @State private var place = HomePlace.today

    var body: some View {
        TabView(selection: $place) {
            Tab("home_place_today", systemImage: "sun.max", value: HomePlace.today) {
                today()
            }
            Tab("home_place_activities", systemImage: "figure.walk", value: HomePlace.activities) {
                placePage(key: "home_place_activities", identifier: "homePlacePageActivities")
            }
            Tab("home_place_add", systemImage: "plus.circle.fill", value: HomePlace.add) {
                placePage(key: "home_place_add", identifier: "homePlacePageAdd")
            }
            Tab("home_place_recipes", systemImage: "book", value: HomePlace.recipes) {
                placePage(key: "home_place_recipes", identifier: "homePlacePageRecipes")
            }
            Tab("home_place_progress", systemImage: "chart.line.uptrend.xyaxis", value: HomePlace.progress) {
                placePage(key: "home_place_progress", identifier: "homePlacePageProgress")
            }
        }
        .tint(placeGreen)
    }

    private func placePage(key: LocalizedStringKey, identifier: String) -> some View {
        Text(key)
            .font(.largeTitle.weight(.semibold))
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .accessibilityIdentifier(identifier)
    }
}
