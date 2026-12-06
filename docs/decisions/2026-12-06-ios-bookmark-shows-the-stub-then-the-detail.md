# The iOS bookmark screen shows the stub, then the detail

## Decision

The iOS bookmark screen renders `BookmarkState`. While `-BookmarkFixture` is set, the first state is the stub `BookmarkStoreTest` builds for id 42 and title "Listed oats". `isBookmarked` is true. The detail fields are empty. `createdAt` and `updatedAt` are `2026-12-06T12:00:00Z`. The bookmark control sends `BookmarkIntent.Bookmark` with that id and that title. The recorded line is `Bookmark 42 Listed oats`. The view then shows the detail state `assertOatDetail` checks. The title is "Oat bowl". The other lines are the fields that assertion checks.

Each line places one value already on that bookmark and adds no sentence. A null scalar is an empty line. An empty list has no rows. The first list row uses the field identifier. A later row uses that identifier plus the index. `categories` stays empty. The time line is the stored integer. The calorie lines are the stored integers. The view does not parse recipe JSON, does not call `toFormatMinutes`, and does not recompute a calorie, a BMI, or a unit conversion.

`BookmarkStore` starts with no opened bookmark. While `-BookmarkFixture` is set, the view keeps these two states on screen and still sends the intent to `store.apply`. It does not replace them from a later store snapshot. Without that argument, the view collects `store.state`.

## Why

`docs/PLAN.md` says a bookmark shows a stub immediately, then replaces it when detail arrives. `BookmarkStoreTest` uses id 42, the stub title "Listed oats", and the detail title "Oat bowl". `assertOatDetail` names the detail fields, including the timestamps of `2026-12-06T12:00:00Z`. `docs/decisions/2026-11-27-strings-stay-in-the-apps.md` keeps the copy in `Localizable.strings`. `BookmarkAdapter` binds the title, the image, the time, and the calories. It calls `toFormatMinutes` for the time and concatenates `kcal` after the calories. Those are a unit conversion and an added word. This screen places the stored integers. `BookmarkStore` does not open a row until an intent, so the fixture states are the two states the test names. The same pattern feeds a `RecipeState` the recipe store does not start with. Detail arrives in that store only by reading the recipe body. This view does not parse that JSON.

## Other ways

- Let `BookmarkStore.apply` load `recipes/42` and show the store snapshot after that call. Swift has no recorded recipe body to give `RecipeStore`, and the view test does not parse recipe JSON.
- Format `time` with `toFormatMinutes` and suffix calories with `kcal`, which is what `BookmarkAdapter` does. The first converts the stored minute count. The second adds a word that is not the stored integer.

## Stood on

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-28-skie-collects-the-store.md`
- `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`
- `docs/examples/ios-log-water.md`
- `docs/PLAN.md`
- `sharedLogic/src/commonTest/kotlin/com/sarmad/mealin/bookmark/BookmarkStoreTest.kt`
- `app/src/main/java/com/qg/caloriecounter/presentation/screen/bottomnav/recipes/BookmarkAdapter.kt`

## Supersedes

None.
