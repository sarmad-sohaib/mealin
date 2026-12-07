# 049 Settings

Status: Blocked

Depends: 048

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/settings/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Settings/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`
  - Remote Config

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
Today opens settings. Settings opens personal info, language, weight settings, and water settings. A unit or language change shows on the next screen that uses it. Restart. The change remains. Android uses Material 3 Expressive. iOS uses SwiftUI with the same four destinations.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - The full first day. Task 050.
