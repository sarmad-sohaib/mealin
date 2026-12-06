# 046 Barcode

Task 027. The work log is `docs/work/046-barcode.md`. No other work log was edited.

`BarcodeScanner` returns the scanned string. `BarcodeResolver` reads `Food.upcCode` on the catalog driver. A row comes back and the HTTP client is not called. It then reads `CustomFood.upcCode`. A stored row comes back through `CustomFoodStore` and the client is not called. A miss sends `GET api/v2/product/{code}.json` on the base URL the caller passes. `status` 1 is stored with task 026, so the id is at least 100001. `status` other than 1 is `BarcodeNotFound`. A body that will not decode is `Unreadable`. A failed call is `Transport`. There is no camera.

Decision: `docs/decisions/2026-12-06-barcode-catalog-then-network.md`.

## Committed

- `f5410f5abb28f27f3abebe568ec5943d04fde3e3` Mark task 027 in progress. Regenerated `docs/BOARD.md`.
- `46620ebbc6e8cd74a8affb17fdc99d2343cf861d` Record that a barcode checks the catalog, then the network. Regenerated `docs/decisions/INDEX.md`.
- `897ea9165c63b1039921600e87fe42398659c19c` Add the failing barcode hit, miss, and malformed JSON tests. No resolver in that commit.
- `4510a1c8ed83324c422b73ad97ec4a7e731aca78` Resolve a barcode from the catalog, then store a network hit. The polyunsaturated assertion in that commit is `0.20250002f`. `(1.5 - 0.5 - 0.25) * 0.27` is that float. The failing commit had asserted `0.2025f`.

## Checks

`./gradlew :sharedLogic:compileAndroidHostTest :sharedLogic:compileTestKotlinIosSimulatorArm64 --offline` failed on `897ea9165c63b1039921600e87fe42398659c19c` before the resolver existed. `:sharedLogic:compileAndroidHostTest` failed. The compiler reported unresolved `BarcodeScanner`, `BarcodeResolver`, `BarcodeResolution`, and `BarcodeFailure` in `BarcodeResolverTest.kt`. `compileTestKotlinIosSimulatorArm64` did not run. Gradle stopped after `compileAndroidHostTest`. BUILD FAILED in 33s.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on `4510a1c8ed83324c422b73ad97ec4a7e731aca78`. BUILD SUCCESSFUL in 1m 9s. `testAndroidHostTest` ran 124 tests, 0 failures: `ActivityCaloriesTest` 7, `ActivityCatalogAndroidTest` 1, `ActivityLogTest` 7, `ArchitectureFitnessTest` 5, `BarcodeResolverTest` 4, `BmiMathTest` 6, `CalorieBudgetTest` 5, `CatalogChecksumTest` 1, `CatalogCopyAndroidTest` 3, `CatalogSchemaTest` 3, `CustomFoodTest` 5, `CustomMealTest` 3, `DateMathTest` 3, `FoodRecognizerTest` 1, `FoodSearchCatalogAndroidTest` 1, `HomeDayStoreTest` 8, `MealLogSnapshotTest` 2, `NutritionMathTest` 5, `OnboardingStoreTest` 3, `PlatformSeamTest` 2, `RecipeStoreTest` 6, `RoundingTest` 5, `SearchRankingTest` 1, `SettingsStoreTest` 12, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1, `UnitConversionTest` 6, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `WeighInTest` 13. `iosSimulatorArm64Test` ran 119 tests, 0 failures: `ActivityCaloriesTest` 7, `ActivityCatalogIosTest` 1, `ActivityLogTest` 7, `BarcodeResolverTest` 4, `BmiMathTest` 6, `CalorieBudgetTest` 5, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `CatalogSchemaTest` 3, `CustomFoodTest` 5, `CustomMealTest` 3, `DateMathTest` 3, `FoodRecognizerTest` 1, `FoodSearchCatalogIosTest` 1, `HomeDayStoreTest` 8, `MealLogSnapshotTest` 2, `NutritionMathTest` 5, `OnboardingStoreTest` 3, `PlatformSeamTest` 2, `RecipeStoreTest` 6, `RoundingTest` 5, `SearchRankingTest` 1, `SettingsStoreTest` 12, `SharedLogicCommonTest` 1, `SharedLogicIOSTest` 1, `UnitConversionTest` 6, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `WeighInTest` 13. Architecture fitness is an Android host test, so it is not in the simulator count. A catalog code sends 0 engine requests and returns food 2 at 89 kcal. A network hit stores id 100001, and the second resolve sends no further request. `BarcodeNotFound` is the miss. `Unreadable` is the malformed body. Catalog food 2 stays 89 kcal.

## Local choices

### The recorded JSON is quoted in the test

Why. `sharedLogic/src/commonTest/resources/barcode/hit.json`, `miss.json`, and `malformed.json` are the fixtures. `commonTest` runs on the Android host and on the simulator. Reading those files from both needs a platform API or a new `expect`/`actual`. This task does not add an `expect`/`actual`. `BarcodeResolverTest` quotes each file, and `MockEngine` returns that quote. The quote and the file are the same bytes. `hit.json` is 590 bytes, `miss.json` is 71, and `malformed.json` is 1. None of them ends with a newline.

Other ways. `expect`/`actual` resource loading. Generate a Kotlin constant from the file in Gradle. The quote is the smaller change.

### Catalog and custom-food reads use the driver

Why. `Food.sq` only selects calories by id. `CustomFood.sq` only reads by id. Both files belong to earlier tasks. This task does not edit a `.sq` file or a migration. The resolver takes the catalog driver and the user driver and runs the UPC selects there.

Other ways. Add `foodByUpc` to those `.sq` files and take them into Owns before the test. Pass a lookup function and leave the SQL out of this task. The catalog hit would then depend on a fake.

### A stored barcode is found before the network

Why. `getFoodByUpc` is the local check in `GetFoodDetailsFromBarCodeUseCase`. After `insertBarcodeResult`, the next scan finds that UPC in the food table. MealIn stores that row in `CustomFood`, not in the catalog. The second resolve of `012345678905` keeps the engine request count at 1 and returns id 100001.

Other ways. Call the network on every catalog miss. The second scan would insert id 100002. Search only the catalog. The stored row would be invisible to the next scan.

### The network food is the Open Food Facts product

Why. `getBarcodeFood` calls `BarCodeScannerApiImpl`, which GETs `https://world.openfoodfacts.org/api/v2/product/$upc.json`. The caller passes the base URL. Tests pass `https://example.test`. No production host is written down. `InsertApiFoodItemUseCase` saves an Edamam hint. `docs/PLAN.md` drops remote name search, so this task does not add that client.

Other ways. Hard-code `https://world.openfoodfacts.org` in the resolver. Call Edamam `searchByUpc`. That is the dropped name-search path.

### `imageId` stays null and `userId` is the caller's value

Why. The user database has no `Image` table, and this task does not add one. `image_url` is left in the JSON and ignored. `docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md` says `userId` is not defaulted to 9999. The test passes `1L`.

Other ways. Add an image table. That is a migration this task does not own. Store `userId` 9999. The custom-food decision rejects that default.

### The miss body is `status` other than 1

Why. `miss.json` is HTTP 200 with `status` 0 and `status_verbose` `product not found`. The result is `BarcodeNotFound`. The sentence is not on the result. A 200 body that will not decode is `Unreadable`. The parser sets `ignoreUnknownKeys` so `status_verbose` does not become `Unreadable`. `mealHttpClient` is unchanged.

Other ways. Treat only a non-success HTTP status as the miss, as `BarCodeScannerApiImpl` does. The status 0 body would be stored as an empty food. Edit `mealHttpClient` to ignore unknown keys. That file is the Ktor setup this task does not touch.

### A non-digit code is looked up like any other string

Why. The four tests use digit codes: the catalog UPC, the product body, the status 0 body, and the malformed body. `BarCodeScannerApiImpl` rejects a non-digit before the request. That check is not one of the fixtures.

Other ways. Add a format error for a non-digit code. The task's Done when list does not name that case.
