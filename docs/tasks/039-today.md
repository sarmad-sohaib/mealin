# 039 Today

Status: In progress

Depends: 038

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/home/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/Home/`
  - `iosApp/iosAppUITests/`

Does not touch:
  - `catalog/catalog.db`
  - paywall screens

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/product-plan.md`

Outcome:
Today shows the day strip, then eaten, burned, and remaining, then breakfast, lunch, dinner, and snacks, then water, then the weight chart with the current weight and weigh-in. From Today the person can open water, a meal row, settings, Add, and weigh-in, and can return. There is no Health Connect card and no premium card. The numbers are the stored day. The screen does not subtract them itself. Android uses Material 3 Expressive. iOS uses SwiftUI with the same blocks.

Done when:
  - The failing journey is committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Search and logging. Task 040.
