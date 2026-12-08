# 038 The five tabs

Status: In progress

Depends: 037

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/navigation/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/home/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Navigation/`
  - `iosApp/iosApp/Home/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
After the plan, Home shows five places in this order: Today, Activities, Add, Recipes, Progress. Add is the center action. The test opens each one and returns to Today. Android uses Material 3 Expressive navigation. iOS uses a SwiftUI tab bar with the same five places.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - The contents of Today beyond the tab. Task 039.
