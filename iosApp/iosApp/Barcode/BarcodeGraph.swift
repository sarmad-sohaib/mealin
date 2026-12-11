import Foundation
import SharedLogic

// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// Composition root: docs/decisions/2026-11-27-constructor-injection.md

struct BarcodeProbe {
    let code: String?
    let body: String?
    let stamp: Bool
}

func barcodeProbe() -> BarcodeProbe {
    let args = ProcessInfo.processInfo.arguments
    let code = argument(after: "-BarcodeCode", in: args)?
        .trimmingCharacters(in: .whitespacesAndNewlines)
    let opened = (code?.isEmpty == false) ? code : nil
    return BarcodeProbe(
        code: opened,
        body: argument(after: "-BarcodeBody", in: args),
        stamp: args.contains("-BarcodeStamp") && opened != nil,
    )
}

@MainActor
func makeBarcodeStore(databases: InstalledDatabases) -> BarcodeStore {
    let probe = barcodeProbe()
    if probe.stamp, let code = probe.code {
        stampCatalogUpc(code: code, foodId: 2)
    }
    let foods = SqlDelightCustomFoodRepository(user: databases.user)
    let clock = SystemClockKt.systemClock()
    let scanner: any BarcodeScanner = if let code = probe.code {
        FixedBarcodeScanner(code: code)
    } else {
        VisionBarcodeScanner()
    }
    let http = if probe.code != nil {
        BarcodeProbeClientKt.barcodeProbeClient(body: probe.body)
    } else {
        MealHttpClientKt.mealHttpClient(engine: IosEngineKt.iosHttpEngine())
    }
    return BarcodeStore(
        scanner: scanner,
        resolver: BarcodeResolver(
            catalog: databases.catalogDriver,
            user: databases.userDriver,
            foods: CustomFoodStore(
                foods: foods,
                ids: IncrementingIdGenerator(start: BarcodeStoreKt.barcodeFoodIdStart(foods: foods)),
                clock: clock,
            ),
            userId: 1,
            baseUrl: BarcodeStoreKt.openFoodFactsBaseUrl,
            http: http,
        ),
        search: SqlDelightFoodSearch(database: databases.catalog),
        foods: foods,
        meals: SqlDelightMealLogRepository(catalog: databases.catalog, user: databases.user),
        storedLog: SqlDelightStoredFoodLog(user: databases.user),
        clock: clock,
    )
}

final class FixedBarcodeScanner: BarcodeScanner {
    private let code: String

    init(code: String) {
        self.code = code
    }

    func __scan() async throws -> String {
        code
    }
}

private func argument(after flag: String, in args: [String]) -> String? {
    guard let index = args.firstIndex(of: flag) else {
        return nil
    }
    let next = args.index(after: index)
    guard next < args.endIndex else {
        return nil
    }
    let value = args[next]
    if value.hasPrefix("-") {
        return nil
    }
    return value
}
