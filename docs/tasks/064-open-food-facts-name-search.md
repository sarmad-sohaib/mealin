# 064 Open Food Facts name search

Status: In progress

Issue: https://github.com/sarmad-sohaib/mealin/issues/64

Depends: 050, 071

Lane: Product

Migration queue: no

Owns:
  - `sharedLogic/src/commonMain/kotlin/com/sarmad/mealin/foodlog/`
  - `sharedLogic/src/commonTest/kotlin/com/sarmad/mealin/foodlog/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/foodlog/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/FoodLog/`
  - `iosApp/iosAppUITests/`
  - `androidApp/src/main/res/values/strings_food.xml`
  - `iosApp/iosApp/Localizable.strings`
  - `sharedLogic/src/commonMain/sqldelight/catalog/com/sarmad/mealin/db/Search.sq`

Does not touch:
  - `catalog/catalog.db`
  - the local FTS query in `Search.sq`, except the comment that name search stays local
  - an Open Food Facts username, password, or API key

Decisions:
  - `docs/decisions/2026-12-19-open-food-facts-name-search-is-separate.md`
  - `docs/decisions/2026-11-27-offline-catalog-and-logs.md`
  - `docs/decisions/2026-12-06-barcode-catalog-then-network.md`

Outcome:
Add keeps the catalog search. A separate action searches Open Food Facts by the submitted name. The person picks one product. The app saves it as a custom food and can log it. The catalog results do not include that product. Offline, the action says it needs a connection and does not change the catalog results.

The read is `GET` against `https://world.openfoodfacts.org`. Full-text name search uses the v1 search that accepts `search_terms`. API v2 search does not. The header is `User-Agent: MealIn/1.0 (https://github.com/sarmad-sohaib/mealin)`. There is no API key. One request is sent when the person submits. Nothing is sent on each keystroke. The app does not write a product back to Open Food Facts.

A saved product uses the custom-food path a barcode miss already uses. The id is at least 100001. The meal row keeps the macro snapshot. Tests use a local client and a recorded body. They do not call Open Food Facts.

The pull request body and the commit that finishes the task each contain this line alone: `Closes #64`.

Done when:
  - The failing shared test is committed before the production change.
  - `./gradlew :sharedLogic:testAndroidHostTest` and `./gradlew :sharedLogic:iosSimulatorArm64Test` are green.
  - The Android journey is green on an emulator or a USB phone.
  - The iOS journey is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - The pull request body contains `Closes #64`.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Replacing catalog search.
  - Search on each keystroke.
  - An Open Food Facts account.
  - Editing `catalog.db`.
