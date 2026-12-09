# 040 Add food

Status: In progress

Depends: 039

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/foodlog/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/home/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/FoodLog/`
  - `iosApp/iosApp/Home/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`
  - the recipe client

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/decisions/2026-12-02-food-search-and-meal-rows.md`
  - `docs/product-plan.md`

Outcome:
Add opens from the center action and from Today. It searches the offline catalog. It has All, My foods, My meals, Scanned, and Described. The person picks breakfast, lunch, dinner, or snacks, opens a food, and logs it. Today shows that meal's stored calories. Restart. The meal is still there. Android uses Material 3 Expressive. iOS uses SwiftUI with the same tabs and meal types.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Editing a logged meal. Task 041.
