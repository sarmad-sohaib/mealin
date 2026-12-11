# 047 Camera and describe

Status: In progress

Depends: 046

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/camera/`
  - `androidApp/src/main/kotlin/com/sarmad/mealin/foodlog/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/`
  - `androidApp/src/main/res/values/strings_camera.xml`
  - `iosApp/iosApp/Camera/`
  - `iosApp/iosApp/FoodLog/`
  - `iosApp/iosApp/Localizable.strings`
  - `iosApp/iosAppUITests/`
  - `sharedLogic/src/commonMain/kotlin/com/sarmad/mealin/camera/`
  - `sharedLogic/src/commonTest/kotlin/com/sarmad/mealin/camera/`

Does not touch:
  - `catalog/catalog.db`

Decisions:
  - `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
  - `docs/decisions/2026-12-07-camera-screen-collects-a-shared-store.md`
  - `docs/decisions/2026-12-11-add-opens-camera-and-describe.md`
  - `docs/product-plan.md`

Outcome:
Add opens the camera and describe. Describe sends the text. Scan sends the photo. The result screen shows `CameraState`. From that result the person can log. The screen does not compute calories. Read the recognizer call in CalorieCounter. If it needs a key that is not in the repo, stop and ask. Device tests use a fixed recognizer. Android uses Material 3 Expressive. iOS uses SwiftUI.

Done when:
  - The failing journeys are committed first.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The `iosAppUITests` scheme is green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Recipes. Task 048.
