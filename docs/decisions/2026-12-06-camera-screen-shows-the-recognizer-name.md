# The camera screen shows the recognizer name

## Decision

`CameraScreen` lives in `androidApp`. There is no camera store. `CameraState` and `CameraIntent` live in `androidApp`. `CameraState` holds the prompt, the photo bytes, and a `RecognizerResult`. The describe field shows the prompt. Its label is `Describe`. The `Analyze` control sends `CameraIntent.Describe` with that prompt. The `Scan` control sends `CameraIntent.Scan` with the photo bytes already on the state. The screen does not open a camera device. It does not use CameraX and it does not request a camera permission. When the result is `RecognizerResult.Foods`, the screen shows `combinedName` through `camera_food_name` in `strings_camera.xml`. `camera_food_name` is `%1$s`. The screen does not read the ingredient rows, does not parse JSON, and does not recompute calories. `MealNavHost` adds the route `Camera`. Water stays the start route. That route calls `FoodRecognizer.describe` and `FoodRecognizer.scan` on `HttpFoodRecognizer` with base URL `https://example.test` and `mealHttpClient(androidHttpEngine())`. The UI test does not use that recognizer. It puts the prompt `oats and milk` and the photo bytes `1, 2, 3` on the state, sends `CameraIntent.Describe`, then shows the fixture name `Oats and milk`.

## Why

Task 030 added `FoodRecognizer` only. Task 030a says there is no camera store and this task does not touch `sharedLogic`. `DescribeFoodFragment` sends the prompt from the describe field through `describeFromAi`. The button text is `Analyze`. `CameraFragment` sends image bytes through `scanFoodFromAi`. The recorded body in `sharedLogic/src/commonTest/resources/recognizer/recorded.json` has `combined_food_name` `Oats and milk`. `FoodRecognizerTest` describes the prompt `oats and milk` and scans the bytes `1, 2, 3`. Both return that name. Task 030 writes no production host. The recipe route already passes `https://example.test`. A screen is not done from a JVM test. The test supplies the text and does not open a camera device.

## Other ways

- Add a `CameraStore` in `sharedLogic`. That edits `sharedLogic`, which this task does not touch.
- Add CameraX and a camera permission so `Scan` captures a photo on the device. The outcome is met when the test supplies text or bytes, and the test must not open a camera device.

## Stood on

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-expect-actual-catalog-copy.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/examples/android-log-water.md`
- `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`
- `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`
- `docs/decisions/2026-12-05-recognizer-posts-one-recorded-body.md`
- `docs/tasks/030a-android-camera.md`
- `DescribeFoodFragment` button `Analyze` and `describeFromAi`
- `CameraFragment` `scanFoodFromAi`
- `app/src/main/res/values/strings.xml` entries `describe`, `scan`, and `analyze`

## Supersedes

None.
