# The bookmark screen shows the opened row

## Decision

`BookmarkScreen` shows `BookmarkState.opened`. It shows `opened.title` as soon as that bookmark is on the state. When that bookmark is replaced, it also shows `imageUrl`, `time`, and `calories` when each of those is present. `strings_bookmark.xml` places those values. `bookmark_calories` is `%1$d kcal`, the suffix `BookmarkAdapter` writes next to `recipe.calories`. `bookmark_time` places the integer. The screen passes `opened.time` and `opened.calories` through. It does not divide minutes the way `toFormatMinutes` does, and it does not recompute calories. The control label is `Bookmark`. The control sends `BookmarkIntent.Bookmark` with `opened.id` and `opened.title`. There is no control when `opened` is null. The screen draws `opened`, so the same row is not drawn a second time from `bookmarks`. The screen does not parse recipe JSON.

## Why

Task 029a shows the stub title as soon as the state contains it, then the detail fields when that state is replaced. `BookmarkStore` writes the stub onto `opened` before detail replaces that same bookmark. `BookmarkStoreTest` uses id 42, the stub title `Listed oats`, then the detail title `Oat bowl`, with `imageUrl`, `time` 15, and `calories` 320 among the fields `assertOatDetail` checks. `BookmarkAdapter` binds the title, the image URL, the time, and the calories on the bookmark row. Recipe browsing beyond that row is out of scope. The UI test can show the stub, send `BookmarkIntent.Bookmark`, and then show the replacement.

## Other ways

- Hide the title until `imageUrl`, `time`, and `calories` are present. The stub title would stay off the screen.
- Show procedures, ingredients, and the macro columns from `assertOatDetail`. `BookmarkAdapter` does not bind those fields, and the task leaves recipe browsing beyond the bookmark row out of scope.

## Stood on

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/examples/android-log-water.md`
- `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`
- `docs/decisions/2026-12-06-bookmark-rows-are-user-database-version-7.md`
- `BookmarkAdapter` binds `title`, `imageUrl`, `time`, and `"${recipe.calories} kcal"`.
- `BookmarkStoreTest` `assertStub` and `assertOatDetail`.

## Supersedes

None.
