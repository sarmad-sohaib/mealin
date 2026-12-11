# 075 Barcode

Task 046. From Add, Scan barcode opens the barcode screen. A catalog hit opens that food and does not use the network. A miss stores the Open Food Facts product and logs it. The screens show `logged.calories`.

## Committed

- `d5f747e` The decision. `BarcodeStore` takes the scanner, the resolver, the search and meal interfaces, `StoredFoodLog`, and a clock. The journey stamps `000000000002` onto food id 2 in the installed catalog. The committed `catalog.db` is unchanged.
- `58d90f5` The failing journeys. `BarcodeStore`, `StoredFoodLog`, and the barcode screen were not in that commit, so the store test did not compile and the scan button was absent.
- `536cb5e` Scan a barcode from Add. A catalog hit opens the medium banana. A miss logs the stored product.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on `536cb5e`. BUILD SUCCESSFUL in 44s. `BarcodeStoreTest` is 10 tests and `BarcodeResolverTest` is 4 tests, 0 failures, on the Android host and on `iosSimulatorArm64`. `testAndroidHostTest` ran 166 tests, 0 failures. `iosSimulatorArm64Test` ran 161 tests, 0 failures. Architecture fitness is an Android host test, so it is not in the simulator count. A catalog code sends 0 engine requests and returns food 2. The catalog log publishes the repository's 105 kcal. A network miss stores id 100001 and the stored log copies 45 kcal, protein 1, fat 1.5, and carbohydrates 6.5.

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest` is green. BUILD SUCCESSFUL in 4m 13s. The runner printed `Finished 29 tests on Pixel 6a - 17`. 0 skipped, 0 failed. `BarcodeJourneyTest` catalog hit took 5.353s and the recorded product took 6.391s.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 29 tests, 0 failures, 750.699 seconds. The catalog hit passed in 21.209 seconds and the recorded product passed in 24.980 seconds.

The Pixel suite finished before the iPhone suite started. The shared-logic suite finished after both.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

`BarcodeStore` does not import a SQLDelight implementation. The apps pass `SqlDelightMealLogRepository` and `SqlDelightStoredFoodLog`. A catalog log uses `logMeal` with quantity 1 and Add's selected meal type. A stored log copies the product's calories, protein, fat, and carbohydrates. The screen prints that calorie line with `food_kcal`.

The probe client throws when the journey does not pass a body. The catalog hit still shows the medium banana, and the failure tag stays absent. The miss journey passes the recorded oat-milk body. The installed base URL is `https://world.openfoodfacts.org`. The stamp writes `upcCode` on the installed copy of food id 2 and does not edit `catalog/catalog.db`.

iOS reloads Today after `apply` returns. Calling that reload from the state collector overlapped the user-database read and crashed SQLite inside `caloriesOnDate`. Add food already reloads after `apply` returns. Serializing every user-database call on one dispatcher would also avoid the overlap, and it would change stores this task does not own.

`FixedMealLogRepository` returns `LoggedFood`. The rebuilt framework exports the Kotlin class as `LoggedFood` and the SQL row as `LoggedFood_`. The fixture is still the medium banana at 89 kcal. Keeping `LoggedFood_` does not conform to `MealLogRepository`.

`DataScannerViewController` is presented, not subclassed. The class is not open. A swipe-down uses the presentation controller delegate and finishes with an empty code. `makeBarcodeStore` is on the main actor because that scanner's delegate is main-actor isolated. The journey still passes the code in and does not open the camera.
