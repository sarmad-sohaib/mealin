# The iOS camera screen collects the camera store

## Decision

The iOS camera screen collects `CameraStore`. The store is the one in `:sharedLogic`. The view shows `CameraState` and sends `CameraIntent`. It does not call `FoodRecognizer`. While `-CameraFixture` is set, `MealNav` builds that store with `FixedFoodRecognizer`. Describe sends the text in the field. Scan sends the bytes `1`, `2`, and `3`. The food name is `combinedName` when the result is foods. A failed result leaves the name empty. The view does not open a camera device. The recorded lines stay `Describe oats and milk` and `Scan 1 2 3`.

## Why

`docs/decisions/2026-11-27-screen-store-in-shared-logic.md` requires one store per screen. A view that calls `describe` and `scan` itself does not show store state or send an intent. The water screen already collects its store with SKIE.

## Other ways

- Keep the recognizer call in the Swift view. Task 030b said not to edit `sharedLogic`. The screen-store decision still requires the store.
- Open `AVCaptureSession` in the view test. The test must not require a device camera.

## Stood on

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-28-skie-collects-the-store.md`
- `docs/examples/ios-log-water.md`
- `docs/tasks/030b-ios-camera.md`
- `sharedLogic/src/commonMain/kotlin/com/sarmad/mealin/camera/CameraStore.kt`

## Supersedes

`docs/decisions/2026-12-06-ios-camera-shows-the-recognizer-food-name.md`
