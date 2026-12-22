# Open Food Facts name search is a separate action

## Decision

Typing a food name still searches only `catalog.db`. Task 064 adds a separate action on Add for a name the catalog does not have. That action calls Open Food Facts. A chosen product is saved as a custom food, the same way a barcode miss is saved. It is not inserted into the catalog, and it is not mixed into the local search results.

The read does not use an API key, a username, or a password. The request sends a `User-Agent` of `MealIn/1.0 (https://github.com/sarmad-sohaib/mealin)`. The app does not write products back to Open Food Facts. The search is one request when the person submits the action. It is not a request on each keystroke. Device tests use a local client and do not call Open Food Facts.

The request is `GET` `https://world.openfoodfacts.org/cgi/search.pl` with `search_terms` set to the submitted name, `json=1`, and `page_size=10`. API v2 `/api/v2/search` does not accept a full-text name. `FoodLogStore` keeps the catalog `Search` intent. `SearchOpenFoodFacts` is the separate intent. It publishes `remoteResults` and leaves `results` as the catalog page. A blank name sends no request. A transport failure publishes `NeedsConnection` and leaves the catalog results as they were. `PickRemote` stores the chosen product with `CustomFoodStore`: the food row, one serving, and the four nutrient groups. The id is at least 100001. `LogMeal` for that stored id writes through `StoredFoodLog` and keeps the macro snapshot. The new `FoodLogStore` constructor arguments default so the fixture food screen still builds with the catalog search and the meal log. Copy lives in `androidApp/src/main/res/values/strings_food.xml` and in the food keys of `iosApp/iosApp/Localizable.strings`. `Search.sq` gains only a comment that name search stays local.

## Why

The catalog stays on the phone so a food name works offline. Open Food Facts already supplies a product when a barcode is not in that catalog. A name that is also missing needs the same kind of escape, without turning the catalog query into a network call. Open Food Facts read requests identify the app with `User-Agent`. A key is required for writes, and this action does not write. The official API notes that full-text search is not on v2 or v3, and that `/cgi/search.pl` is the legacy endpoint that accepts `search_terms`. Search is limited to about 10 requests a minute, so the action waits for submit.

## Other ways

- Search Open Food Facts on every keystroke and merge the hits with the catalog page. Open Food Facts allows about 10 search requests a minute per address, and the local ranking would no longer be the whole result.
- Require an Open Food Facts account and send a username and password on the read. The read API does not require them.
- Download the Open Food Facts database into `catalog.db`. The catalog file stays the imported CaloSync catalog.
- Call Search-a-licious at `search.openfoodfacts.org`. The task names the v1 search that accepts `search_terms`.
- Put the network read on a new store. Add already collects `FoodLogStore`, and a second store would split one screen.

## Stood on

- The person, on 2026-12-19: add the discussed Open Food Facts name search as a future task.
- `docs/decisions/2026-11-27-offline-catalog-and-logs.md`. The catalog stays the offline name search. A logged meal keeps its macro snapshot.
- `docs/decisions/2026-12-06-barcode-catalog-then-network.md`. A barcode miss reads `https://world.openfoodfacts.org` and stores a custom food.
- `docs/decisions/2026-12-11-add-scans-a-barcode.md`. The stored miss uses `CustomFoodStore` and `StoredFoodLog`. The id starts at 100001.
- `docs/decisions/2026-11-27-constructor-injection.md`. The store takes the name-search interface. The app builds the HTTP client.
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`. Offline is the code `NeedsConnection`.
- Open Food Facts API introduction, read operations: a custom `User-Agent` identifies the app. Username and password are for writes. Search is limited to about 10 requests a minute, and search-as-you-type is discouraged. https://openfoodfacts.github.io/openfoodfacts-server/api/
- Open Food Facts API cheat sheet: full-text search is not available in the v2 or v3 server-side API. The legacy v1 search endpoint `/cgi/search.pl` supports keyword search. https://openfoodfacts.github.io/openfoodfacts-server/api/ref-cheatsheet/

## Supersedes

None.
