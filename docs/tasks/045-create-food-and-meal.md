# 045 Create food and create meal

Status: In progress

Depends: 044

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/customfood/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/foodlog/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/CustomFood/`
  - `iosApp/iosApp/FoodLog/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`
  - a new user-database migration

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
From Add, the person creates a food and creates a meal. My foods and My meals show them. Restart. They are still there. Android uses Material 3 Expressive. iOS uses SwiftUI with the same entry points from Add.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Barcode. Task 046.
