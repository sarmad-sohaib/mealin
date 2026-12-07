# 032b iOS journeys

Status: In progress

Depends: 016, 019, 022, 029b

Lane: I

Migration queue: no

Owns:
  - `iosApp/iosAppUITests/`
  - `iosApp/iosApp/Navigation/MealNav.swift`
  - `iosApp/iosApp/Water/WaterScreen.swift`
  - `iosApp/iosApp/Onboarding/OnboardingScreen.swift`
  - `iosApp/iosApp/Bookmark/BookmarkScreen.swift`
  - `iosApp/iosApp/Bookmark/FixedBookmarkRepository.swift`
  - `iosApp/iosApp/FoodLog/FixedFoodLogRepository.swift`
  - `sharedLogic/src/iosMain/kotlin/com/sarmad/mealin/seam/IosEngine.kt`
  - `sharedLogic/build.gradle.kts`

Does not touch:
  - `androidApp/`
  - SQLDelight and the catalog file

Legacy, read only:
  - none

Decisions:
  - `docs/decisions/2026-11-27-test-strategy.md`
  - `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
  - `docs/decisions/2026-12-07-water-opens-onboarding-food-and-bookmarks.md`
  - the Swift interop decision from task 004

Outcome:
Three UI journeys on the simulator. Finish onboarding. Log a food with the network off and assert the snapshot on screen. Bookmark a recipe and assert the stub appears before the detail. The tests drive the UI from the water screen. They do not compute calories. Water opens onboarding, food, and bookmarks.

Why:
The iOS screens are a second client of the same stores. A green Android journey does not prove the SwiftUI wiring.

Done when:
  - The three tests are committed. The water screen opens the three routes those tests walk.
  - iOS app: open iosApp in Xcode and run the `iosAppUITests` scheme on the iOS Simulator or a USB iPhone. If neither is available, say so and do not mark the task Done. Do not upload to TestFlight.
  - `./gradlew :sharedLogic:iosSimulatorArm64Test` is green.

Out of scope:
  - Android journeys.
  - New product behavior.
