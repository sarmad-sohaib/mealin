# 042 Water

Status: In progress

Depends: 041

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/water/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Water/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`
  - reminders and push

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
Today opens the water tracker. The nine containers are there. Logging one adds its amount. Water settings can edit a container. Back returns to Today. Restart. The amount and the edited container remain. Android uses Material 3 Expressive. iOS uses SwiftUI with the same tracker and settings.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - The Progress tab. Task 043.
