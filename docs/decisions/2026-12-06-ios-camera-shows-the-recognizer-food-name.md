# The iOS camera screen shows the recognizer food name

## Decision

There is no camera store. The iOS camera screen calls `FoodRecognizer`. The describe field sends `describe(prompt:)` with the text in that field. The scan control sends `scan(photo:)` with image bytes. The view keeps the returned `RecognizerResult` and shows `Foods.combinedName`. It does not read the row fields, does not parse `recorded.json`, and does not recompute a calorie, a BMI, or a unit conversion. There is no new `expect`/`actual`. There is no `StateFlow` on this screen. The suspend call is `try await recognizer.describe(prompt:)` and `try await recognizer.scan(photo:)`.

While `-CameraFixture` is set, `MealNav` shows this screen on its own stack. The recognizer returns the foods result `FoodRecognizerTest` builds. The combined name is `Oats and milk`. The one row is the oats row from that test: name `Oats`, calories per 100g `100`, protein per 100g `17`, fat per 100g `7`, carbohydrates per 100g `66`, grams `40`. The describe prompt the test types is `oats and milk`. The recorded line is `Describe oats and milk`. The scan bytes are `1`, `2`, and `3`, the photo payload that test posts. The recorded line is `Scan 1 2 3`. The view does not open a camera device. The screen does not construct `HttpFoodRecognizer`.

The navigation title is `Scan`. The describe field is `Describe`. The text control is `Analyze`. The photo control is `Scan`. Those words are the `scan`, `describe`, and `analyze` entries. The food name line places `combinedName` and adds no sentence. Before a result, that line is empty. A failed result leaves the line empty.

## Why

Task 030b says SwiftUI owns the camera and the describe field, there is no camera store, and this task does not touch `sharedLogic`. `FoodRecognizer` is the interface the apps call. `combined_food_name` in `sharedLogic/src/commonTest/resources/recognizer/recorded.json` is `Oats and milk`. The view test does not require a device camera. `docs/decisions/2026-12-05-recognizer-posts-one-recorded-body.md` writes no production host. `docs/decisions/2026-11-27-strings-stay-in-the-apps.md` keeps the copy in `Localizable.strings`. `docs/decisions/2026-11-27-screen-store-in-shared-logic.md` gives other screens a store. This screen has no store because task 030 added `FoodRecognizer` only and task 030b does not edit `sharedLogic`.

## Other ways

- Add a `CameraStore` in `:sharedLogic` and collect `store.state` the way the water screen collects `WaterStore`. Task 030b does not touch `sharedLogic`, and task 030 added `FoodRecognizer` only.
- Open `AVCaptureSession` and capture a simulator photo. The view test must not require a device camera. The photo payload `FoodRecognizerTest` already posts is the three bytes `1`, `2`, and `3`.

## Stood on

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-expect-actual-catalog-copy.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-28-skie-collects-the-store.md`
- `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`
- `docs/decisions/2026-12-05-recognizer-posts-one-recorded-body.md`
- `docs/examples/ios-log-water.md`
- `docs/tasks/030b-ios-camera.md`
- `docs/PLAN.md`
- `sharedLogic/src/commonMain/kotlin/com/sarmad/mealin/recognizer/FoodRecognizer.kt`
- `sharedLogic/src/commonTest/kotlin/com/sarmad/mealin/recognizer/FoodRecognizerTest.kt`
- `sharedLogic/src/commonTest/resources/recognizer/recorded.json`
- `app/src/main/java/com/qg/caloriecounter/presentation/screen/camera/CameraFragment.kt`
- `app/src/main/java/com/qg/caloriecounter/presentation/screen/describeMeal/DescribeFoodFragment.kt`
- `app/src/main/res/values/strings.xml` entries `describe`, `scan`, and `analyze`

## Supersedes

None.
