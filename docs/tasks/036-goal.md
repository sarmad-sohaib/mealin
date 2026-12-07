# 036 Goal

Status: In progress

Depends: 035

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/onboarding/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Onboarding/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`
  - paywall screens

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
After the Part 2 title, the app asks the main goal, the target weight, how fast, then shows the achievable step. The three goal cards, the ruler, the turtle and rabbit, and the chart match `docs/calosync-onboarding.md`. Maintain weight skips the target, the pace, and the chart, and still continues. Next opens the Part 3 title. The goal and the target stay on the store. Android uses Material 3 Expressive. iOS uses SwiftUI with the same steps.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Activity, meals, meal quality, and the plan screens. Task 037.
