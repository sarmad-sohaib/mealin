# Photo and text share one recognizer response

## Decision

`FoodRecognizer` is the interface the apps call. `describe` posts a text prompt and `scan` posts a JPEG payload. Both post to `recognize` on a base URL the caller passes. This task writes no production host. `MockEngine` returns one recorded JSON body for both calls. That body is `combined_food_name` and `ingredients`, the object `parseAiFoodResponse` decodes after `FoodScanner` has checked `input_type`. The recorded body has no `input_type`, because one value cannot be both `text_food_legal` and `image_real_food_legal`. A food row is the ingredient name, calories, protein, fat, and carbohydrates per 100g, and `total_estimated_food_in_grams`. A row is kept when calories per 100g are greater than 0 and less than 900 and protein, fat, and carbohydrates per 100g are not negative. No ingredients is `NoFood`. A body whose rows all fail that check is `InvalidNutrition`. A body that will not decode is `Unreadable`. A failed call is `Transport`. The foods are returned to the caller. `MealFoodLog` has no source column, so this task does not write a meal log and does not add a scan table. Remote Config does not gate the call.

## Why

`DescribeFoodUseCase.describe` and `GetAiFoodDetailsUseCase.invoke` both return food rows from one Gemini `generateContent` call. `FoodScannerRepositoryImpl.parseAndValidate` is the shared parser. MealIn HTTP is Ktor with `MockEngine` fixtures. Firebase AI and Remote Config are not part of MealIn. Task 020's `MealFoodLog` has no source column. `GetAllScannedMealsUseCase` lists custom meals.

## Other ways

- Call Firebase `generativeModel().generateContent` from shared code. The model name is `FoodScannerConfig.MODEL_NAME`, and Remote Config key `aiFoodScanModelName` replaces it. That is a platform SDK and a remote gate.
- Record two bodies, one with `input_type` `text_food_legal` and one with `image_real_food_legal`. The task owns one recorded response, and both use cases parse one JSON object.
- Add a source column on `MealFoodLog` and store the scan there. `MealLog.sq` has no source column, and this task does not migrate `MealFoodLog`.

## Stood on

- `docs/tasks/030-food-recognizer.md`
- `docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-27-no-store-and-health-services.md`
- `sharedLogic/src/commonMain/sqldelight/user/com/sarmad/mealin/db/MealLog.sq`. `MealFoodLog` has no source column.
- `domain/src/main/java/com/qg/caloriecounter/domain/usecase/DescribeFoodUseCase.kt`
- `domain/src/main/java/com/qg/caloriecounter/domain/usecase/GetAiFoodDetailsUseCase.kt`
- `domain/src/main/java/com/qg/caloriecounter/domain/usecase/GetAllScannedMealsUseCase.kt`
- `domain/src/main/java/com/qg/caloriecounter/domain/repository/FoodScannerRepository.kt`
- `data/src/main/java/com/qg/caloriecounter/data/repository/FoodScannerRepositoryImpl.kt`
- `data/src/main/java/com/qg/caloriecounter/data/mapper/AiFoodResponseParser.kt`. Calories per 100g must be greater than 0 and less than 900.
- `data/src/main/java/com/qg/caloriecounter/data/remote/api/FoodScanner.kt`. One `generateContent` model. Text succeeds on `text_food_legal`. A photo succeeds on `image_real_food_legal`.
- `data/src/main/java/com/qg/caloriecounter/data/remote/dto/AiFoodItem.kt`. `parseAiFoodResponse` reads `combined_food_name` and `ingredients`, not `input_type`.

## Supersedes

None.
