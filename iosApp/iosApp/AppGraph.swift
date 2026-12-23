import Foundation
import SharedLogic

// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md

struct AppGraph {
    let shared: SharedGraph

    init() {
        shared = SharedGraph(
            clock: SystemClockKt.systemClock(),
            ids: IncrementingIdGenerator(start: IdGeneratorKt.firstCustomFoodId),
            locale: AppLocale(languageTag: Locale.current.identifier(.bcp47)),
            engine: IosEngineKt.iosHttpEngine(),
            defaultDispatcher: IosEngineKt.iosDefaultDispatcher(),
            ioDispatcher: IosEngineKt.iosIoDispatcher(),
            mainDispatcher: IosEngineKt.iosMainDispatcher()
        )
    }
}
