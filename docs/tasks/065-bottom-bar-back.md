# 065 Bottom bar Back and related platform UX breaks

Status: In progress

Issue: https://github.com/sarmad-sohaib/mealin/issues/65

Depends: 050, 071

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/home/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/navigation/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/start/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/onboarding/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/activity/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/foodlog/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/progress/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/recipes/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/settings/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Home/`
  - `iosApp/iosApp/Navigation/`
  - `iosApp/iosApp/Start/`
  - `iosApp/iosApp/Onboarding/`
  - `iosApp/iosApp/Activity/`
  - `iosApp/iosApp/FoodLog/`
  - `iosApp/iosApp/Progress/`
  - `iosApp/iosApp/Recipes/`
  - `iosApp/iosApp/Settings/`
  - `iosApp/iosApp/Water/`
  - `iosApp/iosApp/Barcode/`
  - `iosApp/iosApp/Camera/`
  - `iosApp/iosApp/CustomFood/`
  - `iosApp/iosAppUITests/`
Does not touch:
  - `catalog/catalog.db`
  - `Search.sq` and the catalog search timing. That is task 066.
  - Open Food Facts name search. That is task 064.

Decisions:
  - `docs/decisions/2026-12-15-official-navigation-owns-the-back-stack.md`
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`

Outcome:
The breaks in https://github.com/sarmad-sohaib/mealin/issues/65 are fixed, except catalog search speed, which is task 066.

1. Android system Back from Activities, Add, Recipes, or Progress returns to Today. Only Back on Today leaves the app.
2. Tapping the selected bottom-bar item pops that tab to its root.
3. Each tab keeps the screen the person left, including a list, a recipe, Add detail, and settings.
4. iOS does not switch tabs on Back. A swipe pops only the current tab's stack.
5. System Back during an unfinished first run sends the same previous-step action as the on-screen Back. It does not return to the splash after Today.
6. An iOS screen in a `NavigationStack` uses the system back button and the swipe. It does not also draw its own Back button.
7. Page backgrounds let content sit under the system bars. iOS 26 can show Liquid Glass in the tab bar and the navigation bar. iOS 18 stays solid green.

Existing journey tags still find the same controls. The pull request body and the commit that finishes the task each contain this line alone: `Closes #65`.

Done when:
  - The failing tests are committed before the production change.
  - `./gradlew :sharedLogic:testAndroidHostTest` and `./gradlew :sharedLogic:iosSimulatorArm64Test` are green.
  - The Android journeys are green on an emulator or a USB phone.
  - The iOS journeys are green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - The pull request body contains `Closes #65`.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Open Food Facts name search.
  - A visual restyle beyond the bars and the page background in item 7.
  - Catalog search speed. That is task 066.
