# 049 Settings

Status: In progress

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
Today opens settings. Settings opens personal info, language, height unit, weight unit, water settings, weight settings, and dark mode. A unit, language, or theme change shows on the next screen that uses it. Restart. The change remains. Android uses Material 3 Expressive in green. iOS 26 and later uses Liquid Glass. Earlier iOS uses solid green SwiftUI. The destinations match.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - The full first day. Task 050.
