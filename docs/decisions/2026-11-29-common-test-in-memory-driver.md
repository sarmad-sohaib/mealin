# commonTest opens an in-memory SQLDelight driver

## Decision

`commonTest` constructs the in-memory `SqlDriver` with `androidx.sqlite:sqlite-bundled` 2.7.1. `BundledSQLiteDriver` opens `:memory:`, and a `SqlDriver` in `commonTest` adapts that connection. `commonMain` takes an `app.cash.sqldelight.db.SqlDriver` and does not import `androidx`. SQLDelight 2.4.1 generates synchronous queries.

The Android host test is a JVM process. The Android archive of `sqlite-bundled` loads `sqliteJni` with `System.loadLibrary`, and that archive contains Android ABIs only. Before `testAndroidHostTest` starts, Gradle extracts the host binary from `androidx.sqlite:sqlite-bundled-jvm` 2.7.1 and sets `androidx.sqlite.driver.bundled.path` and `androidx.sqlite.driver.bundled.name`. The iOS simulator uses the native `BundledSQLiteDriver`, which is AndroidX `NativeSQLiteDriver`.

## Why

`commonTest` is compiled for the Android host and for `iosSimulatorArm64`. `JdbcSqliteDriver` is JVM-only. `NativeSqliteDriver` is native-only. Neither type is visible to that shared test source. SQLDelight 2.4.1 does not publish one in-memory driver for both targets. `androidx.sqlite:sqlite-bundled` 2.7.1 does. A project with no web target uses its synchronous `open`, `prepare`, and `step`. The adapter stays in `commonTest`, so the fitness scan does not see an `androidx` import in `commonMain`.

## Other ways

- An `expect` driver factory, with `JdbcSqliteDriver` on the JVM and `NativeSqliteDriver` on iOS. That is a new `expect`/`actual`. This decision does not add one. The catalog copy remains the only product `expect`/`actual`, and this task does not add it.
- `com.eygraber:sqldelight-androidx-driver` 0.5.0-alpha.11. It also wraps `BundledSQLiteDriver`. Its published POM depends on SQLDelight runtime 2.3.2, and the driver is suspending, so both databases would be generated with `generateAsync = true`.

## Stood on

- SQLDelight 2.4.1, published 2026-10-06, is the latest release in the Maven metadata for `app.cash.sqldelight:gradle-plugin`. The 2.4.1 tag builds with Kotlin 2.3.10. GitHub issue 6391 applies that plugin with Kotlin 2.4.21. GitHub issue 6072, still open, asks SQLDelight to ship a driver for `BundledSQLiteDriver`.
- AndroidX SQLite 2.7.1, released 2026-09-09. The release notes say a project that does not target web keeps the synchronous driver API. The published native source typealiases `BundledSQLiteDriver` to `NativeSQLiteDriver`. The JVM jar contains `natives/osx_arm64/libsqliteJni.dylib` and `natives/linux_x64/libsqliteJni.so`. The Android loader reads `androidx.sqlite.driver.bundled.path` and `androidx.sqlite.driver.bundled.name` before `System.loadLibrary`.
- `docs/decisions/2026-11-27-sqldelight-for-both-databases.md`.
- `docs/decisions/2026-11-27-expect-actual-catalog-copy.md`.
- `docs/decisions/2026-11-28-architecture-fitness-scan.md`.
- `docs/decisions/2026-11-27-test-strategy.md`. The suite stays in `commonTest`.

## Supersedes

None.
