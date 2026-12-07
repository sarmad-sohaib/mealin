import SwiftUI
import SharedLogic

@main
struct iOSApp: App {
    private let graph: AppGraph
    private let water: WaterStore
    private let databases: InstalledDatabases

    init() {
        let graph = AppGraph()
        self.graph = graph
        let installed = OpenInstalledDatabasesKt.openInstalledDatabases()
        databases = installed
        if ProcessInfo.processInfo.arguments.contains("-WaterFixture") {
            water = makeWaterStore(graph: graph, fixture: true)
        } else {
            water = WaterStore(
                repository: SqlDelightWaterRepository(
                    database: installed.water,
                    userDatabase: installed.user,
                ),
                clock: graph.shared.clock,
            )
        }
        _ = graph.shared.clock.now()
    }

    var body: some Scene {
        WindowGroup {
            MealNav(store: water, databases: databases)
        }
    }
}