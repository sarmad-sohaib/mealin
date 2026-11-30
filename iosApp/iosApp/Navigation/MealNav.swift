import SwiftUI
import SharedLogic

struct MealNav: View {
    private let store: WaterStore

    init(store: WaterStore) {
        self.store = store
    }

    var body: some View {
        NavigationStack {
            WaterScreen(store: store)
        }
    }
}
