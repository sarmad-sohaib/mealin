# 044 Activities

Status: In progress

Depends: 043

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/activity/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/home/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Activity/`
  - `iosApp/iosApp/Home/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`
  - Health Connect and HealthKit

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
The Activities tab shows today. The person opens the activity list, logs one, and returns. Today shows the stored burn. Restart. The activity and the burn remain. The screens do not recompute the burn. Android uses Material 3 Expressive. iOS uses SwiftUI with the same path.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Create food. Task 045.
