# Host and simulator tests open the repo catalog

## Decision

`openReadOnlyCatalog` is the catalog-copy `expect`/`actual`. It copies `catalog.db` from the bundle into a directory the caller passes. It skips that copy when the file already there has the same SHA-256 as the bundled checksum. A different checksum replaces the file. The copy is then opened read-only.

`testAndroidHostTest` and `iosSimulatorArm64Test` call that function. They do not open Android assets or the iOS app bundle. Gradle passes `catalog/catalog.db` and `catalog/catalog.db.sha256` to the host test as `mealin.bundled.catalog` and `mealin.bundled.checksum`. It passes the same two files to the simulator test as `SIMCTL_CHILD_MEALIN_BUNDLED_CATALOG` and `SIMCTL_CHILD_MEALIN_BUNDLED_CHECKSUM`. The Android app asset set and the iOS app bundle include those same two files from `catalog/`. The database is not committed a second time.

The actuals open the installed file with `BundledSQLiteDriver.open(path, SQLITE_OPEN_READONLY)`. `androidx.sqlite:sqlite-bundled` is already the driver in `gradle/libs.versions.toml`. `androidMain` and `iosMain` depend on that existing coordinate. `commonMain` does not import `androidx`. A `SqlDriver` in `commonMain` adapts a connection interface. Only the Android and iOS actuals construct `BundledSQLiteDriver`.

## Why

The host test is a JVM process. `AssetManager` does not run there. The simulator test is not the Xcode app target, so it does not see the app bundle. Both commands still have to read the one exported file. `BundledSQLiteDriver` already opens a database on that JVM and on the simulator. `SQLITE_OPEN_READONLY` is the read-only flag that driver publishes. A second SQLite stack would be a new library, and this task does not edit the version catalog.

## Other ways

- Open with `SQLiteDatabase.OPEN_READONLY` on Android and `sqlite3_open_v2` on iOS. The host test cannot call `SQLiteDatabase`. The JVM assertion would use a second opener, and the iOS actual would add a cinterop.
- Copy `catalog.db` into `sharedLogic/src/androidMain/assets` and into `iosApp`. That commits the 35,594,240 byte file twice.

## Stood on

- `docs/decisions/2026-11-27-expect-actual-catalog-copy.md`. The product `expect`/`actual` is this copy.
- `docs/decisions/2026-11-27-fts-built-by-export.md`. The test queries the index the export already built.
- `docs/decisions/2026-11-29-common-test-in-memory-driver.md`. `commonTest` already uses `androidx.sqlite:sqlite-bundled` 2.7.1. This task does not add an `expect` driver factory. Schema tests stay in memory.
- `docs/decisions/2026-11-28-architecture-fitness-scan.md`. The allowlist is one source path per line. The scanner checks the common, Android, and iOS files of one `expect`/`actual`.
- `catalog/catalog.db.sha256` is the hex digest of `catalog/catalog.db` plus a trailing newline. The copy trims that newline.
- `xcrun simctl help spawn` forwards environment variables to the spawned process only when the name has a `SIMCTL_CHILD_` prefix.

## Supersedes

None.
