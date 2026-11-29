# 013 Copy the catalog once

Task 009. The work log number is 013 because `docs/work/001` through `docs/work/012` already exist.

`openReadOnlyCatalog` copies `catalog.db` from the bundle into the directory the caller passes, skips that write when the file already there has the same SHA-256 as the bundled checksum, replaces the file when the checksum differs, and opens the copy read-only.

Decision: `docs/decisions/2026-11-29-host-and-simulator-open-the-repo-catalog.md`.

Food id 2 in `catalog/catalog.db` is `Banana, Medium, 7" - 7 7/8" Long`, 89.0 kcal. `Food` count is 100000. `activities` count is 198. `FoodFTS MATCH 'banana'` includes rowid 2. The checksum file is `d5c80b7c462fa93df10665ecbe27925d283d86a8765d630eff604a7ba2605fdc` plus a trailing newline.

## Committed

- `5f7228f0a743b4ba5888283c2ea6688b5cec49aa` Mark task 009 in progress. Regenerated `docs/BOARD.md`.
- `f0ec4689179e2837aab4fdded801b134e48847d0` Record how the host and simulator tests open the repo catalog.
- `1db43b2a601ec7926281e4fcde92203b7ce0f8db` Fail the catalog copy test before the copy exists.
- `4230464a881f0abb15470e39cb1de9669aa8545c` Copy catalog.db once when the bundled checksum changes.
- `c123c1921831ef52bf4acc8d150cabda1c1e71c1` Merge master into the catalog copy branch.
- `5806482bb539754d6a7ce7436c23962ee2f515d1` Open the copied catalog without a sharedLogic Gradle edit.

## Checks

- `./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on `1db43b2a601ec7926281e4fcde92203b7ce0f8db`. `compileAndroidHostTest` and `compileTestKotlinIosSimulatorArm64` both failed. The compiler reported unresolved `sha256Hex` and `openReadOnlyCatalog`. BUILD FAILED in 3s.
- `./gradlew :sharedLogic:testAndroidHostTest` is green on `4230464a881f0abb15470e39cb1de9669aa8545c`. BUILD SUCCESSFUL in 6s. 39 tests, 0 failures. `CatalogCopyAndroidTest` 3, `CatalogChecksumTest` 1, `ArchitectureFitnessTest` 5, `CatalogSchemaTest` 3, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1, and the nutrition tests from task 010.
- `./gradlew :sharedLogic:iosSimulatorArm64Test` is green on that same commit. BUILD SUCCESSFUL in 30s. 34 tests, 0 failures. `CatalogCopyIosTest` 3, `CatalogChecksumTest` 1, `CatalogSchemaTest` 3, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1, and the nutrition tests from task 010.
- The installed file's SHA-256 matches `catalog/catalog.db.sha256`. A second open with that checksum leaves the file mtime unchanged. Appending one byte makes the next open replace the file. `CREATE TABLE` on the opened catalog fails.
- `./gradlew :androidApp:mergeDebugAssets` put `catalog.db` and `catalog.db.sha256` in `androidApp/build/intermediates/assets/debug/mergeDebugAssets/`. `plutil -lint iosApp/iosApp.xcodeproj/project.pbxproj` reported OK. The Xcode copy script was not run.

## Local choices

### The allowlist lists the common, Android, and iOS files

Why. The fitness scan matches each source path. One `expect` and its two `actual`s are three files, the same shape as the wizard `Platform.kt` lines. One new line would fail `expectAndActualDeclarationsAreOnTheAllowlist`.

Other ways. Put the actuals in the wizard `Platform.kt` files, which are already listed. This task leaves those files in place. List a directory. The scanner compares whole paths.

### SHA-256 lives in commonMain

Why. The copy compares the installed bytes with the bundled checksum before it writes. `commonMain` cannot call `MessageDigest` or CommonCrypto. The empty string and `abc` digests lock that function, and the exported file matches `catalog/catalog.db.sha256`.

Other ways. Hash with `java.security.MessageDigest` on Android and CommonCrypto on iOS. That duplicates the hash or adds another `expect`/`actual`. Add a hashing library. Task 013 owns new version lines.

### The Android actual reads assets from the current application

Why. The copy reads the asset without a `Context` argument. `AppGraph` is task 013. `ActivityThread.currentApplication()` is the application that owns the merged assets. Host tests set `mealin.bundled.catalog` and do not call that path.

Other ways. Add a `Context` parameter. The iOS actual has no `Context`. Pass a bundle reader from each app. That moves the platform read out of the `expect`/`actual`.

### The open does not edit sharedLogic Gradle

Why. Review said `sharedLogic/build.gradle.kts` is outside Owns. The bundle snippets stay in `androidApp/build.gradle.kts` and the iOS copy phase. The host test sets `mealin.bundled.catalog` and `mealin.bundled.checksum`, then opens with `BundledSQLiteDriver` from the `commonTest` classpath. The Android app opens with `SQLiteDatabase.OPEN_READONLY`. iOS loads `libsqlite3` and calls `sqlite3_open_v2` with `SQLITE_OPEN_READONLY`. The simulator test is not the app bundle, so the iOS actual walks from the test executable to `catalog/`.

Other ways. Declare `androidx.sqlite:sqlite-bundled` on `androidMain` and `iosMain`, and pass the repo paths from the test tasks. That is the Gradle hunk the review rejected. Add a second `expect`/`actual` for the driver. The catalog copy is the only product `expect`/`actual`.

## Review fix checks

- Merged `origin/master` before the fix. Tasks 011 and 012 stay Done. Task 009 stays In progress.
- `./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on `5806482bb539754d6a7ce7436c23962ee2f515d1`. BUILD SUCCESSFUL in 24s. Android host: 51 tests, 0 failures. iOS simulator: 46 tests, 0 failures. `CatalogCopyAndroidTest` 3 and `CatalogCopyIosTest` 3 passed, including the second copy and the replaced checksum.
- `git diff origin/master` does not contain `sharedLogic/build.gradle.kts`.
