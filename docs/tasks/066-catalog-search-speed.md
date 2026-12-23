# 066 Catalog food search blocks on the full match

Status: In progress

Issue: https://github.com/sarmad-sohaib/mealin/issues/66

Depends: 050, 071

Lane: Product

Migration queue: no

Owns:
  - `sharedLogic/src/commonMain/sqldelight/catalog/com/sarmad/mealin/db/Search.sq`
  - `sharedLogic/src/commonMain/kotlin/com/sarmad/mealin/foodlog/`
  - `sharedLogic/src/commonTest/kotlin/com/sarmad/mealin/foodlog/`
  - `sharedLogic/src/androidHostTest/kotlin/com/sarmad/mealin/foodlog/`
  - `sharedLogic/src/iosTest/kotlin/com/sarmad/mealin/foodlog/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/foodlog/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/navigation/MealNavHost.kt`
  - `iosApp/iosApp/FoodLog/`

Does not touch:
  - `catalog/catalog.db`
  - Open Food Facts name search. That is task 064.
  - The bottom-bar Back work. That is task 065.

Decisions:
  - `docs/decisions/2026-12-02-food-search-and-meal-rows.md`
  - `docs/decisions/2026-11-27-offline-catalog-and-logs.md`
  - `docs/decisions/2026-11-27-test-strategy.md`
  - `docs/decisions/2026-12-23-catalog-search-pages-the-match.md`

Outcome:
The Add screen still asks for 10 foods. The first page no longer ranks every FTS hit before that limit. `Search.sq` applies the page limit to the match before the serving join and the dedup. The rank order stays the one `SearchRankingTest` locks: exact name, then prefix, then the rest, then the shorter name. A later page does not rebuild the entire hit list.

`FoodLogStore` runs that search on the IO dispatcher, not on the main thread.

A shared test opens the shipped `catalog.db`, searches `banana` with limit 10 and offset 0, and fails if that page is slower than the budget measured on that file before the SQL change. The same test still requires the top ids from that measurement. The three-food ranking test stays. The UI wait is not the speed check.

The pull request body and the commit that finishes the task each contain this line alone: `Closes #66`.

Done when:
  - The failing catalog timing test is committed before the SQL change.
  - `./gradlew :sharedLogic:testAndroidHostTest` and `./gradlew :sharedLogic:iosSimulatorArm64Test` are green.
  - The pull request is not opened until those commands are green.
  - The pull request body contains `Closes #66`.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - A new search API.
  - Search on each keystroke.
  - Editing `catalog.db`.
