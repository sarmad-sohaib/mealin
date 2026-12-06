# The camera screen collects a shared store

## Decision

The camera screen has one `CameraStore` in `:sharedLogic`. The store takes `FoodRecognizer` in its constructor. `CameraState` holds the prompt, the photo bytes, and a `RecognizerResult`. `CameraIntent.Describe` carries the prompt. `CameraIntent.Scan` carries the photo bytes. `apply` calls `describe` or `scan` and publishes the result on `state`. Android and iOS render that state and send those intents. They do not call `FoodRecognizer`. The food name on screen is `combinedName` when the result is `RecognizerResult.Foods`. The screen does not parse JSON and does not recompute calories. Water stays the start route. The camera route collects the store. The UI test shows a fixture `CameraState` and emits `CameraIntent.Describe`. It does not open a camera device.

## Why

`docs/decisions/2026-11-27-screen-store-in-shared-logic.md` requires one store per screen. A route that calls `HttpFoodRecognizer` and keeps `CameraState` in the composable is a second place for the screen rule. The UI test can show the shared state and emit the shared intent, the same way the water screen does.

## Other ways

- Leave the recognizer call in the app and keep `CameraState` next to the screen. The task file said not to edit `sharedLogic`. The screen-store decision still requires the store.
- Open a camera device and capture a photo in the test. The task says the test does not open a camera device.

## Stood on

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`
- `docs/decisions/2026-12-05-recognizer-posts-one-recorded-body.md`
- `docs/examples/android-log-water.md`
- `docs/tasks/030a-android-camera.md`

## Supersedes

`docs/decisions/2026-12-06-camera-screen-shows-the-recognizer-name.md`
