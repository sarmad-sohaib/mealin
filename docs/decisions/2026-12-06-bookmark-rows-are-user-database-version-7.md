# Bookmark rows are user database version 7

## Decision

Bookmarks are the next user migration, `user/migrations/6.sqm`. The same `CREATE TABLE` statement is in `Bookmark.sq`, which is what `Schema.create` runs. `UserDatabase.Schema.version` is 7. `CatalogSchemaTest` asserts that version. Migrating from 0 to 1 still creates no `Bookmark` table. Migrating from 6 to 7 creates `Bookmark`. This migration creates no other table.

The table is named `Bookmark`. It is not named `MealRecipe`. `CatalogDatabase` and `UserDatabase` share the package `com.sarmad.mealin.db`.

`Bookmark.id` is the recipe id. It is the primary key. It is not autoincrement and it is not an `IdGenerator` value. `isBookmarked` is an integer, 1 when bookmarked and 0 when not. The column is not a SQLDelight `Boolean`, so `UserDatabase(driver)` keeps the constructor it already has. `title` is nullable. The stub stores the title the caller passed, including null when the list had none.

The detail columns are `imageUrl`, `category`, `time`, `procedures`, `notes`, `dietType`, `servingSize`, `servingsPerRecipe`, `calories`, `caloriesFromFat`, `totalFat`, `saturatedFat`, `cholesterol`, `sodium`, `totalCarbohydrates`, `dietaryFiber`, `sugars`, `protein`, `vitaminA`, `vitaminC`, `calcium`, `iron`, `ingredients`, `countries`, `categories`, and `difficulty`. On a stub, each of those is empty: null for a scalar, and an empty list for `procedures`, `notes`, `dietType`, `ingredients`, and `countries`. The list had a time, calories, and image, and the stub does not copy them.

`procedures`, `notes`, `dietType`, `ingredients`, and `countries` are one `TEXT` column each. The items are joined with a newline. An empty list is stored as null. Reading null or an empty string returns an empty list. `categories` stays one nullable string. Recipe detail has no categories field, so a replacement writes null.

`createdAt` and `updatedAt` are the epoch milliseconds the caller passes. The table does not default them to `System.currentTimeMillis()`. There is no foreign key. Recipes are not a user-database table.

`BookmarkStore` takes `BookmarkRepository`, `RecipeStore`, and a `Clock` in its constructor. It does not import `SqlDelightBookmarkRepository`. It does not parse recipe JSON and it does not request the recipe list. `BookmarkIntent.Bookmark` writes the stub and publishes it on the store `StateFlow` before `RecipeStore.apply(RecipeIntent.LoadDetail)`. That call is task 028's detail request, `recipes/{id}`.

When that call finishes with no error and `detail.id` equal to the bookmark id, the same id is replaced. The replacement copies the detail fields, including the detail title. `categories` stays null. `isBookmarked` and `createdAt` stay as they were on the stored row. `updatedAt` is the clock again.

When the recipe store reports a `SeamError`, or the detail is missing or has another id, the stub stays. `BookmarkState.error` is that `SeamError`, or `SeamError.Unreadable` when the recipe store reported no code.

`BookmarkIntent.Open` reads one row by id, including a stub and a row whose `isBookmarked` is 0. `BookmarkIntent.SetBookmarked` writes only `isBookmarked`. The list and the id set include rows whose `isBookmarked` is 1. The list is ordered by `createdAt` descending, then `id` descending.

## Why

Task 029 is migration queue step 8. Custom food is version 6, so the next file is `6.sqm`. `Schema.create` does not run `.sqm` files, so a new install and an upgrade from version 6 both need the table. The product contract is the stub, then the detail. Legacy `UpsertBookmarkUseCase` writes one full `BookmarkedRecipe` after the fields already exist. `BookmarkAdapter` binds whatever row is already stored. A collector that only sees the final row would not show that the stub exists. Task 028 already decodes detail. Copying that parser, or requesting the list, would be a second client. The clock decision forbids a system-clock default. Shared code returns `SeamError` instead of an English sentence. A `Boolean` column adapter would change the `UserDatabase` constructor that other tasks already call.

## Other ways

- Wait for detail, then insert one full row, as `UpsertBookmarkUseCase` does. The collector would not see a stub, and a failed detail would leave no row.
- Keep the bookmark on `RecipeStore` and add no table. A restart would drop it, and the migration queue assigns this table to task 029.
- Store each list in its own child table, or name this table `MealRecipe`. This task creates one bookmark table. `MealRecipe` is the Room entity in the shipping database, which this rewrite does not open.

## Stood on

- `docs/PLAN.md` migration queue step 8. The user database holds bookmarks. `foodId` is not this id.
- `docs/tasks/029-bookmark-store.md`. The stub has the id, the title if the list had one, and empty detail fields. A failed detail leaves the stub and an error code. The store calls task 028 for detail.
- `docs/parity.md`. Read one bookmark, list bookmarks, upsert, toggle `isBookmarked`, and the set of bookmarked ids.
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`.
- `docs/decisions/2026-11-27-constructor-injection.md`.
- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`.
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`. `SeamError` is the error code.
- `docs/decisions/2026-11-27-sqldelight-for-both-databases.md`.
- `docs/decisions/2026-11-30-recipe-list-calls-filtered-page.md`. Detail is `recipes/{id}` on the recipe store.
- `docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md`. User migration `5.sqm` makes `Schema.version` 6. The next file is `6.sqm`.
- CalorieCounter `BookmarkedRecipe`, `UpsertBookmarkUseCase`, `SetBookmarkedUseCase`, `GetBookmarkedIdsUseCase`, `GetBookmarksUseCase`, `GetBookmarkByIdUseCase`, and `BookmarkAdapter`.

## Supersedes

None.
