# Forkue is the recipe source

## Decision

MealIn uses Forkue for task 048. The code change belongs to task 048.

1. MealIn uses Forkue for task 048.
2. The licence for a recipe card is CC BY 4.0.
3. The list address is https://forkue.com/open/v1/index.json.
4. The card address is https://forkue.com/open/v1/recipes/{id}.json.
5. The recipe id is the Forkue text id.
6. An example id is 15-minute-garlic-shrimp-linguine.
7. The index supplies the title and the time in minutes.
8. The index supplies an image address when Forkue has an image.
9. The card supplies the calories, the ingredients, and the diet labels.
10. Show the credit "Recipe by Forkue".
11. Link each recipe to the url on its card.
12. Do not keep the cooking steps in the app.
13. Do not keep a method from https://forkue.com/api/recipe.php.
14. Do not call https://api.quantumgrove.tech:8002.
15. Show the bookmark title before the card loads.
16. Keep the bookmark title after the app starts again.
17. The bookmark keeps the Forkue text id.
18. Device tests use a local client.
19. Do not call Forkue from a device test.

The user database is version 7. `Bookmark.id` is an integer. Task 048 owns the next user migration only. That migration is `sharedLogic/src/commonMain/sqldelight/user/migrations/7.sqm`. It makes the user database version 8. It lets `Bookmark.id` store the Forkue text id.

The Recipes tab shows the index. The first eight rows are the list. See all shows every row. Opening a row requests that card. The page title stays Recipes, so the five-place journey still reads that title. `HomePlaces` shows this screen. `StartRoute` and both `StartScreen` files pass it in. Those files are outside this task's Owns. Copy lives in `androidApp/src/main/res/values/strings_recipes.xml` and in the recipe keys of `iosApp/iosApp/Localizable.strings`. A launch without the journey flag calls `https://forkue.com`. The Android journey sets `mealin.recipes.local`. The iOS journey sets `-RecipesLocal`. Both use a local client and do not call Forkue. After a bookmark, the stored row keeps the card title, the minutes, the calories, the ingredients, the diet labels, and the image address when the card has one. It does not keep cooking steps. The fixture screens, `MealNavHost`, and `localRecipeEngine` use the text id. Schema tests assert version 8.

## Why

Task 048 needs a recipe source. Forkue publishes a list and a card. The list has the title and the time. The card has the calories, the ingredients, and the diet labels. The card licence is CC BY 4.0. The credit and the card url are the attribution. The cooking steps stay on Forkue. The bookmark must show its title before the card arrives, and that title must remain after a restart. The stored id is the Forkue text id, so the integer `Bookmark.id` needs the version 8 migration.

## Other ways

- TheMealDB. TheMealDB has no calories. The TheMealDB test key is not for a public application store.
- FatSecret Basic. FatSecret Basic needs an account. FatSecret Basic lets the app store only the recipe id.

## Stood on

- The person, on 2026-12-14: Forkue is the recipe source for task 048, with the list, the card, the credit, and the local device tests above.
- `docs/decisions/2026-12-06-bookmark-rows-are-user-database-version-7.md`. `Bookmark.id` is an integer in version 7.
- `sharedLogic/src/commonMain/sqldelight/user/com/sarmad/mealin/db/Bookmark.sq`. The `id` column is `INTEGER PRIMARY KEY`.
- `UserDatabase.Schema.version` is 7. The newest migration file is `sharedLogic/src/commonMain/sqldelight/user/migrations/6.sqm`.

## Supersedes

`docs/decisions/2026-11-30-recipe-list-calls-filtered-page.md`
