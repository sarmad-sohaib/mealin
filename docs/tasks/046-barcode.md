# 046 Barcode

Status: Blocked

Depends: 045

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/barcode/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/foodlog/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Barcode/`
  - `iosApp/iosApp/FoodLog/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
Add opens barcode scan. The platform scanner returns the code. A code that is in the catalog opens that food and does not call the network. A code that is missing uses Open Food Facts, then the result can be logged from Add. Android uses Material 3 Expressive. iOS uses SwiftUI. The scanner follows the Google and Apple camera guidelines.

Done when:
  - The failing journeys are committed first. The catalog hit proves the network was not required.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Camera describe. Task 047.
