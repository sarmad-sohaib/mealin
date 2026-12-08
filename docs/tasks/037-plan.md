# 037 Activity and the plan

Status: In progress

Depends: 036

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/onboarding/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Onboarding/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`
  - paywall, ads, and the notification-permission screen

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
After the Part 3 title, the app asks activity level, meals per day, and meal quality, then shows predicted weight. Maintain weight skips predicted weight. The Part 4 title, the three plan-progress beats, and the plan result follow. The result shows the reach chart, the goal, the calorie budget, the duration, and the water target. Its button opens Today. The database write happens on the plan result, as in `docs/calosync-onboarding.md`. Force-stop. The calorie budget, water target, and target weight are still there. The screens do not recompute them. No paywall, review list, ad, or notification screen. Android uses Material 3 Expressive. iOS uses SwiftUI with the same steps.

Done when:
  - The failing journey is committed first. It restarts the app and reads the saved budget.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - The five tabs. Task 038.
