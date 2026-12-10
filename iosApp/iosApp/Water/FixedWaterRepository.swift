import Foundation
import SharedLogic

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Goal: task 017 writes it. This screen reads the 0 the store is given.

final class FixedWaterRepository: NSObject, WaterRepository {
    private let rows: [WaterContainer_]
    private let consumed: Int32
    private let goal: Int32

    init(rows: [WaterContainer_], consumed: Int32, goal: Int32) {
        self.rows = rows
        self.consumed = consumed
        self.goal = goal
    }

    func containers() -> [WaterContainer_] {
        rows
    }

    func consumedMillilitres(date: Int32) -> Int32 {
        consumed
    }

    func goalMillilitres() -> Int32 {
        goal
    }

    func logWater(containerId: Int64, date: Int32, atEpochMillis: Int64) {
    }

    func updateContainer(containerId: Int64, name: String, millilitres: Int32, atEpochMillis: Int64) {
    }
}

func makeWaterStore(graph: AppGraph, fixture: Bool) -> WaterStore {
    let repository = fixture ? fixtureWaterRepository() : seededWaterRepository()
    return WaterStore(repository: repository, clock: graph.shared.clock)
}

private func fixtureWaterRepository() -> FixedWaterRepository {
    FixedWaterRepository(
        rows: [
            WaterContainer_(id: 2, name: "Small Glass", millilitres: 250),
            WaterContainer_(id: 9, name: "Travel Bottle", millilitres: 800),
        ],
        consumed: 800,
        goal: 0,
    )
}

private func seededWaterRepository() -> FixedWaterRepository {
    FixedWaterRepository(
        rows: [
            WaterContainer_(id: 1, name: "Water Dispenser Cup", millilitres: 200),
            WaterContainer_(id: 2, name: "Small Glass", millilitres: 250),
            WaterContainer_(id: 3, name: "Tall Glass", millilitres: 300),
            WaterContainer_(id: 4, name: "Large Mug", millilitres: 350),
            WaterContainer_(id: 5, name: "Standard Water Bottle", millilitres: 450),
            WaterContainer_(id: 6, name: "Juice Bottle", millilitres: 500),
            WaterContainer_(id: 7, name: "Sports Bottle", millilitres: 600),
            WaterContainer_(id: 8, name: "Large Water Bottle", millilitres: 750),
            WaterContainer_(id: 9, name: "Travel Bottle", millilitres: 800),
        ],
        consumed: 0,
        goal: 0,
    )
}
