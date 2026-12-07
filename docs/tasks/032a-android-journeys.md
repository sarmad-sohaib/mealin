# 032a Android journeys

Status: In progress

Depends: 015, 018, 021, 029a

Lane: A

Migration queue: no

Owns:
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/navigation/MealNavHost.kt`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/water/WaterScreen.kt`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/onboarding/OnboardingScreen.kt`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/foodlog/FoodScreen.kt`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/bookmark/BookmarkScreen.kt`
  - `androidApp/src/main/res/values/strings_water.xml`
  - `androidApp/src/main/res/values/strings_food.xml`
  - `androidApp/src/main/res/values/strings_bookmark.xml`
  - `androidApp/build.gradle.kts`

Does not touch:
  - `sharedLogic/`
  - `iosApp/`
  - SQLDelight and the catalog file

Legacy, read only:
  - none

Decisions:
  - `docs/decisions/2026-11-27-test-strategy.md`
  - `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
  - `docs/decisions/2026-12-07-water-opens-onboarding-food-and-bookmarks.md`

Outcome:
Three instrumented journeys, and nothing else. Finish onboarding. Log a food while the recipe and barcode engines are offline, using the fixture catalog or the real bundled catalog, and assert the logged row shows the snapshot the store already produced. Bookmark a recipe against a local fake client, and assert the stub appears before the detail.

The tests drive the UI from the water screen. They do not recompute BMR, search rank, or macro math. Water opens onboarding, food, and bookmarks.

Why:
The screens exist. These journeys are the check that the stores are wired. A unit test of a single screen does not walk from onboarding to a saved meal.

Done when:
  - The three tests are committed. The water screen opens the three routes those tests walk.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on a device or emulator. If none is available, say so in the work log and do not mark the task Done.
  - `./gradlew :androidApp:assembleDebug` is green.

Out of scope:
  - iOS journeys. Task 032b.
  - New features found along the way.
