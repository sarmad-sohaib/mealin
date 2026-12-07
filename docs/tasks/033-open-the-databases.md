# 033 Open the catalog and the user database

Status: In progress

Depends: 032a, 032b

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `iosApp/iosApp/`
  - `iosApp/iosAppUITests/`
  - the platform code that opens the user database, under `sharedLogic/src/androidMain/` and `sharedLogic/src/iosMain/`

Does not touch:
  - `catalog/catalog.db`
  - SQLDelight migrations
  - ads, billing, Health Connect, HealthKit, or Remote Config

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/decisions/2026-11-27-offline-catalog-and-logs.md`
  - `docs/product-plan.md`

Outcome:
The installed Android app and the installed iOS app open `catalog/catalog.db` and the user database. Search for banana returns the real catalog food, the medium banana at 89 kcal. Logging water writes the user database. Open the app again and the water is still there. Stand-in repositories are gone from the paths this task wires.

Why:
The catalog file is already imported. The phone never opens it, so search cannot work offline.

Done when:
  - The failing tests are committed before the production change. The commits are not squashed.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - `./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green if shared code changed.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Navigation to every screen. Task 034.
  - Copying a person's existing CaloSync meals off their phone.
