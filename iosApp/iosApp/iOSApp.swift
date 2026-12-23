import SwiftUI
import UIKit
import SharedLogic

@main
struct iOSApp: App {
    private let graph: AppGraph
    private let water: WaterStore
    private let databases: InstalledDatabases

    init() {
        let graph = AppGraph()
        self.graph = graph
        if ProcessInfo.processInfo.environment["MEALIN_UI_TEST"] == "1" {
            UIView.setAnimationsEnabled(false)
        }
        if ProcessInfo.processInfo.arguments.contains("-FreshInstall") {
            clearInstalledUserDatabases()
        }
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
            MealNav(
                store: water,
                databases: databases,
                io: graph.shared.ioDispatcher,
                clock: graph.shared.clock,
            )
        }
    }
}