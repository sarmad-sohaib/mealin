import SwiftUI
import SharedLogic

@main
struct iOSApp: App {
    private let graph: AppGraph
    private let water: WaterStore

    init() {
        let graph = AppGraph()
        self.graph = graph
        water = makeWaterStore(
            graph: graph,
            fixture: ProcessInfo.processInfo.arguments.contains("-WaterFixture"),
        )
        _ = graph.shared.clock.now()
    }

    var body: some Scene {
        WindowGroup {
            MealNav(store: water)
        }
    }
}