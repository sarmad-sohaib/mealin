# 083 Screens use the graph clock

Task 069. `AppGraph` is the only place that reads the system clock for a production screen. It passes that clock into each store. Activity, settings, progress, recipes, add food, create food, barcode, camera, and the start route stop calling `Clock.System` or the iOS system clock. A test can pass one clock and every store in that session sees it.

## Committed

- `678e5e2` The task is In progress. The Owns list now names the unit-test paths the Done when list requires.
- `e8fc680` The failing graph clock test. A fixed clock passed into `AppGraph` already reached the stores the test built, and production screens still read `Clock.System` or `systemClock()`.
- `0466db0` Production screens take the graph clock. Android and iOS `AppGraph` are the only remaining system-clock readers in those apps.
- This commit records the checks.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :androidApp:testDebugUnitTest --rerun-tasks` is green. BUILD SUCCESSFUL in 24s. `testAndroidHostTest` ran 175 tests, 0 failures. `testDebugUnitTest` ran 2 tests, 0 failures. `GraphClockTest` passed. It builds `AppGraph` with a clock fixed at `2026-01-15T12:00:00Z`, then builds `HomeDayStore` and `WaterStore` with that graph clock. The home day is `15012026`. The water repository is asked for that same date. The scan finds no `Clock.System` in `androidApp` outside `AppGraph.kt`, and no `systemClock()` in `iosApp` outside `AppGraph.swift`.

The failing test commit ran `./gradlew :androidApp:testDebugUnitTest --tests com.sarmad.mealin.GraphClockTest`. That run failed at the production-screen scan.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -destination 'generic/platform=iOS Simulator' -configuration Debug build` is green. ** BUILD SUCCEEDED **. The first compile failed because Progress rebuilt the returning goal store without the clock. After that call passed the stored clock, the same build succeeded.

This task's Done when list is the two Gradle unit-test commands. It is not a screen or journey task, so no emulator or iOS Simulator UI run was required. No Firebase App Distribution. No TestFlight.

## Local choices

The composition root still builds each store in the screen holder from task 071. The holder now receives the graph clock and passes it into the store constructor. The other way was to build every store on `AppGraph` and hand the finished store to the screen. That would move database opening into the graph and overlap task 071's holders.

Today, water, and meal detail on the start route also take the graph clock. The task outcome names the start route, and those stores already took a `Clock`. Fixture routes take the same clock so a fixture session cannot disagree with the graph.

The Owns list gained the Android unit-test path and the shared seam test path. The Done when list requires a failing test, and the original Owns list named only production sources.

Closes #69
