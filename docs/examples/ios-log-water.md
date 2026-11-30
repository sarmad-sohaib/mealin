# iOS log water

This is the iOS screen pattern. Later iOS screens copy this file.

Decisions:

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-28-skie-collects-the-store.md`

## Collect the store

`WaterScreen` keeps a `WaterStore`. It reads `store.state.value` for the first frame, then collects with `for await state in store.state`. A tap sends `try await store.apply(intent:)`. A sealed intent is switched with `onEnum(of:)`.

The view shows `consumedMillilitres`, `goalMillilitres`, and `remainingMillilitres` from that state object. It does not add container sizes. Each container row shows that container's own `name` and `millilitres`.

`WaterContainer` is exported to Swift as `WaterContainer_`. `WaterIntent.LogWater` is `WaterIntentLogWater()`. `WaterIntent.SelectContainer` is `WaterIntentSelectContainer(containerId:)`.

`:sharedLogic` applies plugin `co.touchlab.skie` 0.10.16. The version is only in `gradle/libs.versions.toml`. The Xcode build still runs `:sharedLogic:embedAndSignAppleFrameworkForXcode`. Default-argument interop stays off.

## Copy

User-visible words live in `iosApp/iosApp/Localizable.strings`. The millilitre line is `water_millilitres`. The screen passes the state's integer through that format.

## Navigation

`MealNav` is the start view. `iOSApp` creates one `WaterStore` and passes it to `MealNav`. The greeting `ContentView` stays in the project.

## Test

`iosAppUITests` launches with `-WaterFixture`. That store state already contains consumed 800 ml, goal 0 ml, and remaining 0 ml. The containers on that state are Small Glass, 250 ml, and Travel Bottle, 800 ml. The test reads the three totals from the screen. It does not add the container sizes. Tapping container 9 records `SelectContainer 9`. Tapping Log water records `LogWater`. The consumed line is still `800 ml`.

The goal on the state is 0. This screen does not choose a goal.
