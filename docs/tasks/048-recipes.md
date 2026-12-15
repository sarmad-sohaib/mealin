# 048 Recipes

Status: In progress

Depends: 047

Lane: Product

Migration queue: yes

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/recipes/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/bookmark/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Recipes/`
  - `iosApp/iosApp/Bookmark/`
  - `iosApp/iosAppUITests/`
  - `sharedLogic/src/commonMain/kotlin/com/sarmad/mealin/recipes/`
  - `sharedLogic/src/commonTest/kotlin/com/sarmad/mealin/recipes/`
  - `sharedLogic/src/commonMain/kotlin/com/sarmad/mealin/bookmark/`
  - `sharedLogic/src/commonMain/sqldelight/user/com/sarmad/mealin/db/Bookmark.sq`
  - `sharedLogic/src/commonMain/sqldelight/user/migrations/7.sqm`

Does not touch:
  - `catalog/catalog.db`
  - `https://api.quantumgrove.tech:8002`
  - `https://forkue.com/api/recipe.php`
  - a user migration other than `7.sqm`

Decisions:
  - `docs/decisions/2026-12-15-ios-sqlite-stays-locked-for-one-statement.md`
  - `docs/decisions/2026-12-14-forkue-is-the-recipe-source.md`
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
The Recipes tab uses Forkue. The user database is version 7, and `Bookmark.id` is an integer. This task owns migration `7.sqm` only. That migration makes the user database version 8 and lets `Bookmark.id` store the Forkue text id.

1. MealIn uses Forkue for task 048.
2. The licence for a recipe card is CC BY 4.0.
3. The list address is https://forkue.com/open/v1/index.json.
4. The card address is https://forkue.com/open/v1/recipes/{id}.json.
5. The recipe id is the Forkue text id.
6. An example id is 15-minute-garlic-shrimp-linguine.
7. The index supplies the title and the time in minutes.
8. The index supplies an image address when Forkue has an image.
9. The card supplies the calories, the ingredients, and the diet labels.
10. Show the credit "Recipe by Forkue".
11. Link each recipe to the url on its card.
12. Do not keep the cooking steps in the app.
13. Do not keep a method from https://forkue.com/api/recipe.php.
14. Do not call https://api.quantumgrove.tech:8002.
15. Show the bookmark title before the card loads.
16. Keep the bookmark title after the app starts again.
17. The bookmark keeps the Forkue text id.
18. Device tests use a local client.
19. Do not call Forkue from a device test.

The Recipes tab lists recipes, opens See all, opens a recipe, and bookmarks it. Android uses Material 3 Expressive. iOS uses SwiftUI with the same list, See all, and detail.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - `./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Settings. Task 049.
