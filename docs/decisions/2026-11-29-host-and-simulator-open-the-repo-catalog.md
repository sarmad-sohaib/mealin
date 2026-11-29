# Host and simulator tests open the repo catalog

## Decision

`openReadOnlyCatalog` is the catalog-copy `expect`/`actual`. It copies `catalog.db` from the bundle into a directory the caller passes. It skips that copy when the file already there has the same SHA-256 as the bundled checksum. A different checksum replaces the file. The copy is then opened read-only.

The Android app asset set and the iOS app bundle include `catalog/catalog.db` and `catalog/catalog.db.sha256`. The database is not committed a second time. This task does not edit `sharedLogic/build.gradle.kts`.

`testAndroidHostTest` is a JVM process, so it does not read Android assets. Before it calls the copy, it points `mealin.bundled.catalog` and `mealin.bundled.checksum` at the repo files and opens the installed file with `BundledSQLiteDriver` and `SQLITE_OPEN_READONLY`. That driver is already on the `commonTest` classpath. The Android app opens the same installed file with `SQLiteDatabase.OPEN_READONLY`.

`iosSimulatorArm64Test` is not the Xcode app target, so it does not see the app bundle. The iOS actual reads `catalog.db` from the bundle when the resource is there. Otherwise it walks from the test executable to the repo files. It loads `libsqlite3` and opens the installed file with `sqlite3_open_v2` and `SQLITE_OPEN_READONLY`. `commonMain` does not import `androidx`.

## Why

Android assets and the iOS bundle are the platform read. The host test has no `AssetManager`, and the simulator test is not the app target. Both commands still have to read the one exported file. `sharedLogic/build.gradle.kts` is not in this task's Owns paths. `commonTest` already depends on `androidx.sqlite:sqlite-bundled` 2.7.1, and iOS already has `libsqlite3`. `SQLiteDatabase` is part of the Android SDK.

## Other ways

- Add `androidx.sqlite:sqlite-bundled` to `androidMain` and `iosMain`, and pass the repo paths from the Gradle test tasks. Those lines would be an edit to `sharedLogic/build.gradle.kts`, which this task does not own.
- Open with `JdbcSqliteDriver` on the host and `NativeSqliteDriver` on iOS through a second `expect`/`actual`. The catalog copy is the only product `expect`/`actual`.

## Stood on

- `docs/decisions/2026-11-27-expect-actual-catalog-copy.md`. The product `expect`/`actual` is this copy.
- `docs/decisions/2026-11-27-fts-built-by-export.md`. The test queries the index the export already built.
- `docs/decisions/2026-11-29-common-test-in-memory-driver.md`. `commonTest` already uses `androidx.sqlite:sqlite-bundled` 2.7.1. This task does not add an `expect` driver factory. Schema tests stay in memory.
- `docs/decisions/2026-11-28-architecture-fitness-scan.md`. The allowlist is one source path per line. The scanner checks the common, Android, and iOS files of one `expect`/`actual`.
- `catalog/catalog.db.sha256` is the hex digest of `catalog/catalog.db` plus a trailing newline. The copy trims that newline.

## Supersedes

None.
