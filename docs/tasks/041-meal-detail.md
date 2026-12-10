# 041 Meal detail

Status: In progress

Depends: 040

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/home/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/foodlog/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Home/`
  - `iosApp/iosApp/FoodLog/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
From a meal row on Today, the app opens that meal. It lists the logged foods and their stored calories. The person can change the amount or remove a food. Today updates. Restart. The edit remains. Android uses Material 3 Expressive. iOS uses SwiftUI with the same detail.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Water. Task 042.
