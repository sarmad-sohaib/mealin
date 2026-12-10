# 074 Create food and create meal

Task 045. From Add, the person creates a food and a meal. My foods and My meals show them. Restart. They are still there. The screens do not calculate calories.

## Committed

- `89b710f` The decision. `CreateFoodStore` stores the typed food, one gram serving, and the four macros. The next id is one greater than the highest stored custom food, and at least 100001. `CreateMealStore` saves a catalog hit as `isScan` 0. It does not write Today.
- `a7f8446` The failing journeys. Create food was not on Add in that commit, so `create-food-open` was absent. That commit also adds `CreateFoodStoreTest` and `CreateMealStoreTest` before the stores exist. Each test file declared its own `FixedClock`, and those two private classes clashed. `92b9a5b` uses the food-log `FixedClock`.
- `92b9a5b` Create food and create meal from Add. The journey stores Kitchen oats and Tuesday bowl. Tuesday bowl is the medium banana at quantity 1.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --offline` is green on `92b9a5b`. BUILD SUCCESSFUL in 40s. `CreateFoodStoreTest` is 2 tests and `CreateMealStoreTest` is 2 tests, 0 failures, on the Android host and on `iosSimulatorArm64`. `testAndroidHostTest` ran 156 tests, 0 failures. `iosSimulatorArm64Test` ran 151 tests, 0 failures.

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 3m 5s. The runner printed `Finished 27 tests on Pixel 6a - 17`. 0 skipped, 0 failed. `CreateFoodJourneyTest` took 10.856s.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 27 tests, 0 failures, 701.111 seconds. `CreateFoodJourneyTest` passed in 56.011 seconds.

The Pixel suite finished before the iPhone suite started. The shared-logic suite finished after both.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

`CreateFoodStore` takes `CustomFoodRepository`, a `Clock`, and user id 1. It does not import a SQLDelight implementation. The id comes from the stored rows, not from the composition-root generator. A blank name, a macro below 0, and a serving quantity at or below 0 do not write. The serving is gram, gram weight 1, and the quantity the person typed. The four macros are copied onto `CustomNutrientMacros`. The other nutrient groups stay at the existing defaults.

`CreateMealStore` takes `FoodSearchRepository`, `CustomMealRepository`, and a `Clock`. Search hits are catalog foods. Save writes `isScan` 0, quantity 1, and `customMealDate`. A custom food is not an ingredient. The meal is not logged onto Today. `customMealDate` is internal so this store uses the same date as `CustomMealStore`.

My foods opens create food. My meals opens create meal. Back drops the draft. After a save, Add reads the shelves again. The journey reads Kitchen oats and Tuesday bowl from those shelves after a restart, and Today eaten stays 0. Barcode, the camera, and describe stay later tasks.
