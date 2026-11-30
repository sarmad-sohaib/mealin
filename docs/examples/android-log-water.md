# Android log water

This is the Android screen pattern. A screen takes store state and sends intents. Later Android screens copy this shape.

Decisions:

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`

User-visible copy is in `androidApp/src/main/res/values/strings_water.xml`. `MealNavHost` is the start composable. It has no navigation library.

## State

`WaterScreen` takes a `WaterState` and shows the millilitres already on that object. It shows `consumedMillilitres`, `goalMillilitres`, and `remainingMillilitres`. It lists each container name and marks `selectedContainerId`. It does not add container sizes, and it does not compute remaining from the goal.

```kotlin
WaterScreen(
    state = state,
    onIntent = onIntent,
)
```

The UI test uses this fixture. `consumedMillilitres` is already 1300. The container sizes stay on the containers.

```kotlin
WaterState(
    containers = listOf(
        WaterContainer(
            id = 2L,
            name = "Small Glass",
            millilitres = 250,
        ),
        WaterContainer(
            id = 9L,
            name = "Travel Bottle",
            millilitres = 800,
        ),
    ),
    selectedContainerId = 9L,
    consumedMillilitres = 1300,
    goalMillilitres = 1750,
    remainingMillilitres = 640,
)
```

## Intent

A container button sends `WaterIntent.SelectContainer(containerId)`. The log button sends `WaterIntent.LogWater`. `MealNavHost` collects `WaterStore.state` and passes the intent to `WaterStore.apply`. The screen does not call `WaterRepository`.

## Test

`androidApp/src/androidTest/kotlin/com/sarmad/mealin/water/WaterScreenTest.kt` opens `WaterScreen` with the fixture. The host activity is `WaterScreenActivity` in `androidApp/src/debug`, so the test runs in the app process. It reads `water_consumed`, `water_goal`, `water_remaining`, and `water_log` from `strings_water.xml` and asserts that text. The log click captures `WaterIntent.LogWater`. The test does not construct a `WaterRepository`, and it does not add the container sizes.
