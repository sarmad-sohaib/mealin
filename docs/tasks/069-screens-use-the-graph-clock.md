# 069 Screens build stores with the system clock

Status: In progress

Issue: https://github.com/sarmad-sohaib/mealin/issues/69

Depends: 050, 071

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/`
  - `androidApp/src/test/kotlin/com/sarmad/mealin/`
  - `iosApp/iosApp/`
  - `sharedLogic/src/commonMain/kotlin/com/sarmad/mealin/seam/`
  - `sharedLogic/src/commonTest/kotlin/com/sarmad/mealin/seam/`

Does not touch:
  - `catalog/catalog.db`
  - Store rules. A store still takes a `Clock` in its constructor.

Decisions:
  - `docs/decisions/2026-11-27-constructor-injection.md`
  - `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`

Outcome:
`AppGraph` is the only place that reads the system clock for a production screen. It passes that clock into each store. Activity, settings, progress, recipes, add food, create food, barcode, camera, and the start route stop calling `Clock.System` or the iOS system clock at the screen. A test can pass one clock and every store in that session sees it.

The pull request body and the commit that finishes the task each contain this line alone: `Closes #69`.

Done when:
  - The failing test that passes a fixed clock through the graph is committed before the production change.
  - `./gradlew :sharedLogic:testAndroidHostTest` and `./gradlew :androidApp:testDebugUnitTest` are green.
  - The pull request is not opened until those commands are green.
  - The pull request body contains `Closes #69`.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Moving database work onto the IO dispatcher. That is task 067.
