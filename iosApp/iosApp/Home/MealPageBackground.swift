import SwiftUI

// Back: docs/decisions/2026-12-22-bottom-bar-back-and-tab-stacks.md
// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md

private let mealPageFill = Color(red: 0xF4 / 255.0, green: 0xFB / 255.0, blue: 0xF7 / 255.0)
private let mealPageDarkFill = Color(red: 0x10 / 255.0, green: 0x21 / 255.0, blue: 0x1E / 255.0)

extension View {
    func mealPageBackground() -> some View {
        modifier(MealPageBackground())
    }
}

private struct MealPageBackground: ViewModifier {
    @Environment(\.colorScheme) private var colorScheme

    private var fill: Color {
        colorScheme == .dark ? mealPageDarkFill : mealPageFill
    }

    func body(content: Content) -> some View {
        if #available(iOS 26, *) {
            content
                .scrollContentBackground(.hidden)
                .background(fill.ignoresSafeArea())
                .toolbarBackground(.automatic, for: .navigationBar)
                .toolbarBackground(.automatic, for: .tabBar)
        } else {
            content
                .background(fill.ignoresSafeArea())
                .toolbarBackground(fill, for: .navigationBar)
                .toolbarBackground(fill, for: .tabBar)
                .toolbarBackground(.visible, for: .navigationBar)
                .toolbarBackground(.visible, for: .tabBar)
        }
    }
}
