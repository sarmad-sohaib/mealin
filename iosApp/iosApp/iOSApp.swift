import SwiftUI

@main
struct iOSApp: App {
    private let graph = AppGraph()

    init() {
        _ = graph.shared.clock.now()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}