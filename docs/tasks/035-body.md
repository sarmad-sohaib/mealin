# 035 Profile

Status: In progress

Depends: 034

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/onboarding/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Onboarding/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
After the Part 1 title, one screen shows gender, age, height, and current weight. The defaults, the units, and the four pickers match `docs/calosync-onboarding.md`. There is no trust step. Next opens the Part 2 title. The answers stay on the onboarding store. They are not written to the database yet. Android uses Material 3 Expressive. iOS uses SwiftUI with the same screen.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - The goal steps. Task 036.
