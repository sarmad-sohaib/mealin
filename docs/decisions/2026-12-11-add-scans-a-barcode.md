# Add scans a barcode

## Decision

From Add, Scan barcode opens the barcode screen. Back returns to Add and does not log a meal. `BarcodeStore` takes `BarcodeScanner`, `BarcodeResolver`, `FoodSearchRepository`, `CustomFoodRepository`, `MealLogRepository`, `StoredFoodLog`, and a `Clock`. It does not import a SQLDelight implementation. `BarcodeIntent.Scan` reads the scanner. A blank code leaves the state as it is. A catalog hit publishes that food's name, id, and `firstServingId`. A hit with no serving leaves the state as it is. The store does not call the network. The resolver already returns a catalog row before HTTP. The shipped `catalog.db` has no `upcCode` values, and this task does not edit that file. The journey stamps `000000000002` onto food id 2, the medium banana, in the installed copy, then scans that code. The probe HTTP client throws if it is called. The banana still opens. A code that is not in the catalog uses the resolver's Open Food Facts request. The installed base URL is `https://world.openfoodfacts.org`. The journey's client returns the recorded product body instead of calling that host. The screen shows the stored name. A stored food with no serving leaves the state as it is. A failure publishes `BarcodeFailure` and clears an opened food. `BarcodeIntent.Log` with a blank meal type, or with no opened food, does nothing. A catalog log calls `MealLogRepository.logMeal` with the opened id, the opened serving, quantity 1, and the meal type already selected on Add. A stored log calls `StoredFoodLog` with that food's stored calories, protein, fat, and carbohydrates, its serving id, and quantity 1. The screen shows `logged.calories`. It does not calculate them. The id generator for a stored miss starts at one greater than the highest stored custom-food id, and at least 100001. `barcodeFoodIdStart` is that rule. Android's scanner is the Google code scanner. Play services owns the camera, so this app does not request the camera permission. Image processing stays on the device. iOS uses `DataScannerViewController` for barcodes, with highlighting on. `NSCameraUsageDescription` says MealIn uses the camera to read the barcode on a food package. The journey passes the code in and does not open a camera. Copy lives in `androidApp/src/main/res/values/strings_food.xml` and in the barcode keys of `iosApp/iosApp/Localizable.strings`. The store, `StoredFoodLog`, and `BarcodeStoreTest` live in `sharedLogic`. `InstalledDatabases` gains `catalogDriver` and `userDriver` so the screen can pass the drivers the resolver already takes. Those open functions, the manifests, the version catalog, and the two Gradle files are outside the task's original Owns.

## Why

Add can search and create a food, and it cannot scan. The resolution rules already live in `BarcodeResolver`. A journey cannot prove a catalog hit from the committed database, because every `upcCode` is empty and the installed catalog is opened read-only. Stamping the installed copy exercises the same SQL the resolver runs, and the throwing client shows that the hit did not need the network. A custom food id is not a catalog id, so the meal log's catalog snapshot cannot store the Open Food Facts result.

## Other ways

- Open a CameraX preview in the app and request `CAMERA`. The code scanner is the Google API that keeps the camera in Play services, and a custom preview would process frames in this app.
- Call Open Food Facts before the catalog read. A code that is already on the device would wait on the network, and a closed client would hide the banana.
- Log the stored food through `MealLogRepository.logMeal`. That read looks up the catalog and fails for an id at or above 100001.

## Stood on

- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/decisions/2026-12-06-barcode-catalog-then-network.md`
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-27-constructor-injection.md`
- `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`
- `docs/decisions/2026-12-11-create-food-and-meal-from-add.md`
- `docs/product-plan.md` step 046
- The Google code scanner keeps the camera in Play services and does not ask this app for a camera permission. `DataScannerViewController` is the system scanner, and the camera purpose string has to name the barcode on a package.

## Supersedes

None.
