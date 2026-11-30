import Foundation
import SharedLogic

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
