# Add creates a food and a meal

## Decision

From Add, My foods opens create food and My meals opens create meal. Back returns to Add and does not write. `CreateFoodStore` takes `CustomFoodRepository`, a `Clock`, and a user id. It does not import a SQLDelight implementation. The installed user id is 1, the same id a meal log already stores. `CreateFoodIntent.Save` stores the trimmed name, the calories, protein, carbs, and fat the person entered, and one serving. The serving unit is gram, the plural is grams, the abbreviation is g, the gram weight is 1, and the quantity is the number they entered. Those four numbers are also stored on `CustomNutrientMacros`. Minerals, vitamins, and fatty acids stay at the defaults `CustomNutrientInput` already uses. A blank name, a macro below 0, or a serving quantity at or below 0 does nothing. The id is one greater than the highest stored custom-food id, and at least 100001, so a new process does not reuse 100001. The composition root still passes `IncrementingIdGenerator`. `CreateMealStore` takes `FoodSearchRepository`, `CustomMealRepository`, and a `Clock`. It does not import a SQLDelight implementation. Search publishes catalog hits. Adding a hit keeps that id, its name, and `firstServingId`. A hit that is not on the results, a hit with no serving, and a second add of the same id do nothing. Save with a blank name, a blank meal type, or no foods does nothing. A save writes `isScan` 0, a null image, quantity 1, and the UTC date from `customMealDate`. That function in `CustomMealStore` becomes internal so this store uses it. The meal is not written onto Today. The ingredient is a catalog hit. A custom food is not an ingredient, because the meal repository snapshots catalog rows. After a save, Add reads the shelves again. My foods and My meals show the stored names. The screens send the typed numbers and the selected meal type. They do not calculate calories. Copy lives in `androidApp/src/main/res/values/strings_food.xml` and in the create keys of `iosApp/iosApp/Localizable.strings`. The stores and `CreateFoodStoreTest` and `CreateMealStoreTest` live in `sharedLogic`. Those paths are outside this task's Owns. Barcode, the camera, and describe stay later tasks. There is no photo, no unit picker, no paywall, and no ad.

## Why

Add already draws My foods and My meals and does not create either one. The composition-root generator starts at 100001 in memory, so the next food after a restart would collide with the food that is still there. A meal stored with `isScan` 1 would show under Scanned. The shelf names have to be the rows that are still there after a restart.

## Other ways

- Keep the composition-root generator for this screen. The second food after the process ends would fail the insert.
- Save the meal with `isScan` 1, or log it onto Today. My meals would stay empty, or Today would gain a meal this task does not ask for.
- Let the screen sum the meal. Today and the meal row would be a second calculation beside the snapshot the repository already stores.

## Stood on

- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/decisions/2026-12-09-add-food-reads-the-stored-day.md`
- `docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md`
- `docs/decisions/2026-11-30-locale-tag-and-long-ids.md`
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-27-constructor-injection.md`
- `docs/product-plan.md` step 045
- CaloSync shows Create food on My foods and Create meal on My meals. The paywall after a save stays out. The photo and the serving-unit list stay out. The serving is the gram default.

## Supersedes

None.
