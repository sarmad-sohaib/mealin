# 076 Camera and describe

Task 047. From Add, Camera and Describe open one screen. Describe sends the text. Scan sends the photo. The result shows `CameraState`. Log writes one snapshot. The screen shows `logged.calories`.

## Committed

- `505d6ea` The decision. `CameraStore` takes the recognizer, `StoredFoodLog`, and a clock. The installed app returns `RecognizerError.Transport` and does not call Gemini. The journey uses a fixed recognizer. Owns now includes the camera strings and the shared store.
- `3d65474` The failing journeys. `CameraIntent.Log`, `recognizedFoodId`, and `CameraState.logged` were not in that commit, so the store test did not compile.
- `be94b88` Open the camera and describe from Add. Describe trims the prompt. Scan stores the photo bytes. Log sums the scaled rows.
- `cca7765` Dismiss the describe keyboard before Today. That commit touches only `AddCameraScreen.swift` and `CameraJourneyTest.swift`.

## Checks

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test :androidApp:connectedDebugAndroidTest --offline` is green on `be94b88`. BUILD SUCCESSFUL in 3m 39s. `testAndroidHostTest` ran 170 tests, 0 failures, 40 files. `iosSimulatorArm64Test` ran 165 tests, 0 failures, 39 files. Architecture fitness is an Android host test, so it is not in the simulator count. `CameraStoreTest` is 5 tests and 0 failures on both. Describe with the trimmed prompt `oats and milk` logs food id 100001, date 11122026, and the scaled oats row. Scan logs the sum of the oats and milk rows. A blank prompt, a failed result, a blank meal type, and a missing writer do not log.

The connected runner printed `Finished 31 tests on Pixel 6a - 17`. 0 skipped, 0 failed. Suite duration 3m 13.14s. `CameraJourneyTest.describeShowsTheFoodAndLogsIt` passed in 6.272s. `scanSendsThePhotoAndLogsTheFood` passed in 5.042s. `CameraScreenTest.sendsDescribeIntentAndShowsFixtureFoodName` passed in 1.040s.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green on `cca7765`. ** TEST SUCCEEDED **. 31 tests, 0 failures, 840.218 seconds. Describe passed in 23.666 seconds. Scan passed in 21.335 seconds. `PlanJourneyTest` passed both tests, 56.677 seconds and 57.345 seconds.

The same iOS command failed once before the keyboard commit: describe left the keyboard up and the Today hit point was `{-1, -1}`. Scan passed in that run. After `cca7765`, a camera-only run passed describe in 24.590 seconds and scan in 21.981 seconds. A later full scheme run failed only in `PlanJourneyTest.testMaintainSkipsPredictedWeightAndTheButtonOpensToday`: MealIn crashed with `EXC_BAD_ACCESS` in `sqlite3DbMallocRawNNTyped` while `ActivityStore` read weight logs. The camera journeys passed in that run. The re-run above passed the plan test and the camera journeys. This task does not edit `ActivityStore`.

`cca7765` does not change Android or `sharedLogic`, so the Pixel result on `be94b88` still covers the connected command.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

`FoodScanner.scanFood` and `FoodScanner.describeFood` in CalorieCounter call `Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel().generateContent`. That needs a Google AI key. The key is not in this repo. The installed app uses `ClosedFoodRecognizer`, returns `RecognizerError.Transport`, and does not open a socket. The journey sets `mealin.camera.fixed` on Android and `-CameraFixed` on iOS. `FixedFoodRecognizer` returns Oats, 100 kcal per 100g, 40g. Scan sends the bytes 1, 2, and 3. The journey does not open a camera device.

`CameraStore` does not import a SQLDelight implementation. The apps pass `SqlDelightStoredFoodLog`. A foods result sums one snapshot with `getCalculatedCalories`, `getProteinCalculated`, `getFatCalculated`, and `getCarbohydratesCalculated`: `quantityActual` 100, `gramWeight` 1, `quantityUser` equal to the row's grams. The meal id is 100001, the serving id is 1, and the quantity is 1. The screen prints `logged.calories` with `food_kcal`.

iOS sets the camera state from `store.state.value` after `apply` returns. Calling the user-database write from the state collector overlapped the read, the same overlap task 046 recorded. The describe field uses `@FocusState` and the test dismisses the keyboard before it taps Today.

The fixture camera screen still builds `CameraStore(recognizer:)` with no log writer. `CameraIntent.Log` on that fixture does nothing. `CameraScreenTest` still passes on both platforms.
