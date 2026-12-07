# 048 Recipes

Status: Blocked

Depends: 047

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/recipes/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/bookmark/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Recipes/`
  - `iosApp/iosApp/Bookmark/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`
  - `https://api.quantumgrove.tech:8002`

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
The Recipes tab lists recipes, opens See all, opens a recipe, and bookmarks it. The stub title shows before the detail. Restart. The bookmark remains. This task does not start until an open-source recipe API is chosen. If it is not chosen, stop and ask. Do not pick one. Do not call the CaloSync host. Device tests use a local client. Android uses Material 3 Expressive. iOS uses SwiftUI with the same list, See all, and detail.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Settings. Task 049.
