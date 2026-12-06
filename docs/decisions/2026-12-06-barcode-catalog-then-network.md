# A barcode resolves in the catalog, then on the network

## Decision

`BarcodeScanner` returns the code string the platform scanned. `BarcodeResolver.resolve` takes that string. It reads `Food.upcCode` from the catalog driver. A row is returned and the HTTP client is not called. It then reads `CustomFood.upcCode` from the user driver. A row is returned through `CustomFoodStore` and the client is not called. Otherwise it sends `GET api/v2/product/{code}.json` on a base URL the caller passes, using the Ktor client from task 013. This task writes no production host. The body is `code`, `status`, and the `product` fields `BarcodeResponse.toDomain` copies into `BarcodeFood`. Unknown keys are ignored by the parser in this package. The shared client is left as task 013 wrote it. `status` 1 is stored with `CustomFoodStore`: the food row, one serving, and the four nutrient groups. The id comes from that store, so it is at least 100001. `userId` is the caller's value. `imageId` stays null. `status` other than 1, and an HTTP status outside 200 through 299, are `BarcodeNotFound`. A 200 body that will not decode is `Unreadable`. A failed call is `Transport`. Those results do not carry `status_verbose` or the legacy "Product not found for UPC" sentence. The catalog and custom-food reads are `SqlDriver` statements in this package. `Food.sq` stays as it is. There is no camera, and the OkHttp and Darwin engines stay as they are. `InsertApiFoodItemUseCase` saves an Edamam search hint. Remote name search is dropped, so this task does not add that client.

## Why

`GetFoodDetailsFromBarCodeUseCase` returns `getFoodByUpc` when that row exists and otherwise calls `getBarcodeFood`. After `insertBarcodeResult`, the next scan finds that row by UPC in the same food table. MealIn keeps catalog rows and custom foods in two databases, and a stored barcode is a custom food. `BarCodeScannerApiImpl` requests `https://world.openfoodfacts.org/api/v2/product/$upc.json`. A non-success status fails with `Product not found for UPC: $upc`. A body that throws fails with `Failed to parse response`. Shared code returns codes. `Food.sq` selects calories by id only. This task does not edit a `.sq` file another task owns, and it does not add a user table. `commonTest` runs on the Android host and on the simulator. Opening a resource file from both needs a platform API or a new `expect`/`actual`. The tests quote the JSON files.

## Other ways

- Add `foodByUpc` to `Food.sq` and `foodByUpc` to `CustomFood.sq`. Those files belong to the catalog and custom-food tasks. This task would have to take them into Owns before the test.
- Follow `BarCodeScannerApiImpl` and treat only a non-success HTTP status as a miss. A 200 body with `status` 0 and `status_verbose` `product not found` would then be stored as an empty food, and the miss fixture would not be a code.
- Call Edamam `searchByUpc` and `insertApiFoodItem`, as `SearchFoodUseCase` does for a UPC. `docs/PLAN.md` drops remote name search. The barcode client in `BarCodeScannerApiImpl` is the Open Food Facts product URL.

## Stood on

- `docs/tasks/027-barcode.md`
- `docs/PLAN.md`. Network stays limited to recipes, a barcode that is not in the catalog, and the recognizer. Custom food ids start at 100001.
- `docs/parity.md`. The barcode rows name `BarcodeResolverTest`.
- `docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`. A miss is a code such as `BarcodeNotFound`.
- `docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md`. The id is the generator's value. `userId` is not defaulted to 9999.
- `docs/decisions/2026-11-27-constructor-injection.md`
- `domain/src/main/java/com/qg/caloriecounter/domain/usecase/foodlog/GetFoodDetailsFromBarCodeUseCase.kt`
- `domain/src/main/java/com/qg/caloriecounter/domain/usecase/InsertBarCodeResultUseCase.kt`
- `domain/src/main/java/com/qg/caloriecounter/domain/usecase/foodlog/IsFoodItemInDbUseCase.kt`
- `domain/src/main/java/com/qg/caloriecounter/domain/usecase/foodlog/InsertApiFoodItemUseCase.kt`
- `domain/src/main/java/com/qg/caloriecounter/domain/model/food/BarcodeFood.kt`
- `app/src/main/java/com/qg/caloriecounter/core/utils/BarCodeScanner.kt`. The platform returns the raw code. The empty-scan sentence stays in the app.
- `data/src/main/java/com/qg/caloriecounter/data/remote/api/barcode/BarCodeScannerApiImpl.kt`
- `data/src/main/java/com/qg/caloriecounter/data/remote/dto/barcode/BarcodeResponse.kt`
- `data/src/main/java/com/qg/caloriecounter/data/mapper/FoodMappers.kt`. `BarcodeResponse.toDomain`, `BarcodeFood.toFood`, `toFoodMeasurement`, and the four nutrient mappers.
- `sharedLogic/src/commonMain/sqldelight/catalog/com/sarmad/mealin/db/Food.sq`. The only catalog food query is `foodById`.
- `sharedLogic/src/commonMain/sqldelight/user/com/sarmad/mealin/db/CustomFood.sq`. The only custom-food read is `foodById`.

## Supersedes

None.
