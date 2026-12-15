# 050 The first day

Status: In progress

Depends: 049

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - production source, unless a journey cannot finish without a fix on the screen it is walking. That fix is a commit after the failing test.
  - `catalog/catalog.db`

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
On the installed Android app and the installed iOS app, with no test shortcut: splash, intro, the profile screen, the goal pages, activity, meals per day, meal quality, the plan, Today, add a catalog food, log water. Language is not in this walk. Force-stop. The budget, the meal, and the water are still there. The test does not recompute calories.

Done when:
  - The failing journeys are committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - A screen that is not in `docs/product-plan.md`.
