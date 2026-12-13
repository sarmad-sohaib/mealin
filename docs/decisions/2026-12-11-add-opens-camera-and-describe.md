# Add opens the camera and describe

## Decision

From Add, Camera and Describe open one screen. Back returns to Add and does not log. `CameraStore` still takes `FoodRecognizer`. It also takes `StoredFoodLog` and a `Clock`. It does not import a SQLDelight implementation. The one-argument constructor the fixture already calls passes no log and `Clock.System`, so `CameraIntent.Log` does nothing on that fixture. A blank prompt does not call the recognizer. `Describe` and `Scan` publish `RecognizerResult` on `CameraState`. The food name is `combinedName` when the result is `RecognizerResult.Foods`. `CameraIntent.Log` with a blank meal type, with no foods result, or with no rows does nothing. A foods result sums one snapshot and logs it through `StoredFoodLog`. Each row uses `getCalculatedCalories`, `getProteinCalculated`, `getFatCalculated`, and `getCarbohydratesCalculated` with `quantityActual` 100, `gramWeight` 1, `quantityUser` equal to that row's grams, and the per-100g value as the actual macro. That is the calorie line `caloriesPer100g * grams / 100`. The meal id on the log is `recognizedFoodId` 100001, the serving id is 1, and the quantity is 1. The screen shows `logged.calories`. It does not calculate them.

`FoodScanner.scanFood` and `FoodScanner.describeFood` call `Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel().generateContent`. That call needs the Firebase project's Google AI key. The key is not in this repo. Remote Config and Firebase stay out. The installed app does not call Gemini and does not invent a key or a host. A launch without the journey flag uses a recognizer that returns `RecognizerError.Transport` and does not open a socket. The journey sets the flag and uses a fixed recognizer that returns the recorded oats row: Oats, 100 kcal per 100g, 40g. Scan sends the bytes 1, 2, and 3. The journey does not open a camera device.

Copy lives in `androidApp/src/main/res/values/strings_camera.xml` and in the camera keys of `iosApp/iosApp/Localizable.strings`. The store and `CameraStoreTest` live in `sharedLogic`. Those paths, and the two string files, are outside the task's original Owns. The fixture camera screen stays the screen that collects a store built with `FixedFoodRecognizer` and does not log.

## Why

Add can search, create, and scan a barcode, and it cannot describe a meal or send a photo. The recognizer already returns the foods. The screen has to show that state and log it without a second calorie formula. The live CalorieCounter call is Firebase Gemini, and this repo has no key for it.

## Other ways

- Call `generativeModel().generateContent` from the app. That needs a key this repo does not have, and it is the platform SDK the recognizer decision declined.
- Open a camera device in the journey and capture a photo. The journey uses a fixed recognizer, and the camera screen test does not open a camera device.
- Log each ingredient as its own meal. Today would sum those rows, and the calorie line on the result would be one ingredient unless the screen added them.

## Stood on

- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/decisions/2026-12-07-camera-screen-collects-a-shared-store.md`
- `docs/decisions/2026-12-05-recognizer-posts-one-recorded-body.md`
- `docs/decisions/2026-12-11-add-scans-a-barcode.md`
- `docs/product-plan.md` step 047
- `sharedLogic/src/commonMain/kotlin/com/sarmad/mealin/nutrition/NutritionCalculations.kt`
- `data/src/main/java/com/qg/caloriecounter/data/remote/api/FoodScanner.kt`. `scanFood` and `describeFood` call `generativeModel().generateContent`.
- `domain/src/main/java/com/qg/caloriecounter/domain/model/food/AiFoodItem.kt`. The logged calorie line is `caloriesPer100g * totalEstimatedFoodInGrams / 100`.

## Supersedes

None.
