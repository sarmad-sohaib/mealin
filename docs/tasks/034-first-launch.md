# 034 First launch and return

Status: In progress

Depends: 033

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/navigation/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/start/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Navigation/`
  - `iosApp/iosApp/Start/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`
  - paywall, ads, and notification screens

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
A new install shows the splash logo, then intro. Language is not on this path. Intro has Start now and Continue as a guest. Start now opens the Part 1 title from `docs/calosync-onboarding.md`. Continue as a guest sets a calorie target, with the same presets and range as CaloSync, and opens Today. An install that already has a saved profile opens Today. The test walks those openings on Android and iOS. Android uses Material 3 Expressive. iOS uses SwiftUI. The layouts are new. The order and the words are CaloSync's.

Done when:
  - The failing journeys are committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - The profile screen. Task 035.
