# 081 Open Food Facts name search

Task 064. Add keeps the catalog search. A separate action searches Open Food Facts by the submitted name. The person picks one product. The app saves it as a custom food and can log it. The catalog results do not include that product. Offline, the action says it needs a connection and does not change the catalog results.

## Committed

- `5dbced7` The task is In progress. The decision records the separate submit action, the v1 `search_terms` read, and the custom-food save before the code.
- `dfcbe39` The failing shared test. The store still had only the catalog search, so the new intents and the recorded search body did not compile.
- `cf785d8` Catalog search stays local. The separate action reads `cgi/search.pl`, stores the pick as a custom food, and logs the snapshot.
- `5149c2e` Swift passes the Open Food Facts store arguments. The iOS designated initializer does not take the Kotlin defaults.
- `01de678` The iOS journey looks up the catalog banana as a button, the same way the Add journey already does.
- This commit records the checks.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green. BUILD SUCCESSFUL. `testAndroidHostTest` ran 175 tests, 0 failures. `iosSimulatorArm64Test` ran 170 tests, 0 failures. `OpenFoodFactsNameSearchTest` is 6 tests, 0 failures, on the Android host and on `iosSimulatorArm64`. Catalog search sends 0 engine requests. A submitted name reads `search_terms` and `User-Agent`. A pick stores an id of at least 100001, and a later catalog search for oat milk is empty. The stored log keeps 45 kcal. A closed network publishes `NeedsConnection` and leaves the catalog names. A blank name sends 0 requests.

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest` is green. BUILD SUCCESSFUL in 4m 26s. The runner printed `Starting 37 tests` and `Finished 37 tests` on Pixel 6a - 17. 0 skipped, 0 failed. The Open Food Facts journeys alone were also green: 2 tests, 0 failed.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 36 tests, 0 failures, 1028.818 seconds. `OpenFoodFactsJourneyTest` passed both tests, 19.346 seconds and 25.773 seconds.

The first iOS Open Food Facts run failed because the journey looked for the catalog banana as a static text. Catalog hits on Add are buttons. After that lookup matched `AddFoodJourneyTest`, the two journeys passed, and the full scheme passed. Android and iOS did not run at the same time.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

The read is `GET` `https://world.openfoodfacts.org/cgi/search.pl` with `search_terms`, `json=1`, and `page_size=10`. API v2 search does not accept a full-text name. The header is `User-Agent: MealIn/1.0 (https://github.com/sarmad-sohaib/mealin)`. There is no API key. One request is sent when the person submits.

`FoodLogStore` keeps the catalog `Search` intent. `SearchOpenFoodFacts` publishes `remoteResults` and leaves `results` as the catalog page. `PickRemote` stores the chosen product with `CustomFoodStore`, the same custom-food path a barcode miss uses. The id starts at 100001. `LogMeal` for that stored id writes through `StoredFoodLog` and keeps the macro snapshot.

The new `FoodLogStore` constructor arguments default so the Android fixture food screen still builds with the catalog search and the meal log. The iOS designated initializer does not take those defaults, so Swift passes `ClosedOpenFoodFactsNameSearch`, a nil custom-food store, a nil stored log, and user id 1 on that fixture store. Add builds the HTTP client, or the local probe when the journey asks for it.

Device tests use a local client and a recorded body. Android reads extras `mealin.off.local` and `mealin.off.body`. iOS reads `-OpenFoodFactsLocal` and `-OpenFoodFactsBody`. A missing body refuses the call. The journeys do not call Open Food Facts.

`Search.sq` gains only a comment that name search stays local. Copy lives in `strings_food.xml` and in the food keys of `Localizable.strings`.

Closes #64
