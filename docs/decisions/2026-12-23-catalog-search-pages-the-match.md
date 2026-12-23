# Catalog search pages the match before the serving join

## Decision

`Search.sq` ranks the FTS match and applies a window limit to that ranked match. The serving join runs only for the rows inside that window. `SqlDelightFoodSearch` walks those windows, drops the same duplicate foods the old query dropped, and stops when the requested unique page is full. A later page starts at the next ranked window. It does not rebuild the whole match.

The rank order stays the order `SearchRankingTest` locks. The duplicate key stays the old key: catalog rows collapse on the trimmed name, the macros, and the first serving. The row kept for a duplicate group is the lowest id that has an image, or the lowest id when none has an image.

`FoodLogStore` takes an IO dispatcher. Catalog search runs on that dispatcher. The constructor argument defaults to `Dispatchers.Unconfined`, so existing tests and the barcode store still build. Production Add and the fixture food screen pass the platform IO dispatcher.

The catalog timing test opens the shipped `catalog.db`, searches `banana` with limit 10 and offset 0, and fails when that page is slower than the duration measured on that file before this SQL change. The same test requires the top ids from that measurement.

## Why

The old query used `LIMIT -1`, joined a serving onto every FTS hit, deduplicated the whole match, and only then applied the page limit. `banana` on the shipped catalog matches 646 foods. That first page took about 2.9 seconds on this machine, and a later page paid the same cost. The Add screen asks for 10 foods. Ranking the match and joining a serving only for a window keeps that page on the same ids without reading every serving. Search on the caller froze the screen, because Android launches `apply` on the main thread. `StartStore.confirmGuest` already hops to the IO dispatcher passed into the constructor.

## Other ways

- Keep `LIMIT -1` and only move the old query onto the IO dispatcher. The screen would stop freezing, and the first page would still rank and join every hit before the limit.
- Apply `LIMIT 10` to the ranked match and then dedup that page. On the shipped catalog that first `banana` page returned 8 foods, and the top ids were not the ids the full query returned.
- Dedup in Kotlin after loading every ranked hit and every serving. The first page would keep the old ids, and a later page would still rebuild the entire hit list.

## Stood on

- `docs/decisions/2026-12-02-food-search-and-meal-rows.md`. Search reads `Food` and `FoodFTS`. The three-food fixture order is locked.
- `docs/decisions/2026-11-27-offline-catalog-and-logs.md`. Name search reads the catalog file on the phone.
- `docs/decisions/2026-11-29-host-and-simulator-open-the-repo-catalog.md`. The host test and the simulator test open the repo catalog.
- `docs/decisions/2026-11-27-constructor-injection.md`. The store takes the dispatcher in its constructor.
- `docs/decisions/2026-12-07-first-launch-is-a-start-store.md`. `StartStore` already runs the guest write on the passed IO dispatcher.
- `docs/decisions/2026-12-19-open-food-facts-name-search-is-separate.md`. New `FoodLogStore` constructor arguments default so existing screens still build.
- Measured on `catalog/catalog.db`: `banana`, limit 10, offset 0, top ids `568`, `15713`, `25002`, `25971`, `46119`, `46697`, `69733`, `71882`, `72787`, `73920`.

## Supersedes

None.
