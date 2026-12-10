# 043 Progress

Status: In progress

Depends: 042

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/progress/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Progress/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`
  - Health Connect and HealthKit

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
The Progress tab shows weight. The person logs a weight, opens weight settings, changes the goal through the goal steps, and opens personal info. Restart. The weight and the goal remain. Android uses Material 3 Expressive. iOS uses SwiftUI with the same path.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - The Activities tab. Task 044.
