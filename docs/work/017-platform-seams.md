# 013 Platform seams

Task 013. The work log is `docs/work/017-platform-seams.md` because `docs/work/016-lets-go-chunk.md` already exists. That chunk log was not edited.

`SharedGraph` takes a clock, an id generator, a locale, an HTTP engine, and three dispatchers. It creates one Ktor client. `AppGraph` in `androidApp` and `AppGraph.swift` construct that graph. The wizard greeting stays. `MealNavHost` was not created.

Decision: `docs/decisions/2026-11-30-locale-tag-and-long-ids.md`.

## Committed

- `8483ad69a3a57cbf2a72bea4cc8e3a97ea741ed2` Mark task 013 in progress. Regenerated `docs/BOARD.md`.
- `101a4846306602dc0a02fc6618e77966eff42094` Record that the locale is a language tag and ids are longs. Regenerated `docs/decisions/INDEX.md`.
- `3da2f53cc854edaa79c697fb571fb26a6ad9a5eb` Add the failing recorded JSON client test. No client in that commit.
- `0d258b5025d30ecab92384505c328816bb5035d5` Pass a clock, ids, and locale into one Ktor client.

## Checks

`./gradlew :sharedLogic:compileAndroidHostTest :sharedLogic:compileTestKotlinIosSimulatorArm64` failed on `3da2f53cc854edaa79c697fb571fb26a6ad9a5eb`'s test before that commit. Both tasks failed. The only compiler error was `Unresolved reference 'mealHttpClient'` in `PlatformSeamTest.kt`. The build reported 2 failures and finished in 2s.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test :androidApp:assembleDebug` was green on `0d258b5025d30ecab92384505c328816bb5035d5` before the import order in the test file was tidied in that same commit. The build finished in 1m 29s and also linked `linkDebugFrameworkIosSimulatorArm64`. `testAndroidHostTest` ran 53 tests, 0 failures: `PlatformSeamTest` 2, `ArchitectureFitnessTest` 5, `CatalogSchemaTest` 3, `CatalogChecksumTest` 1, `CatalogCopyAndroidTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 48 tests, 0 failures: `PlatformSeamTest` 2, `CatalogSchemaTest` 3, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. `assembleDebug` succeeded.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' -derivedDataPath /tmp/mealin-013-ios build` succeeded. The product is `/tmp/mealin-013-ios/Build/Products/Debug-iphonesimulator/MealIn.app`.

The simulator greeting was not confirmed. `device_open` on host `local` and device `4E59DF84-C43F-4459-8A5B-CB52EFAD7531` returned an `agent-device` command. Install failed with:

```
Error (DEVICE_IN_USE): ios device 4E59DF84-C43F-4459-8A5B-CB52EFAD7531 is owned by session "t3-07787a135db1c65b8a42394d" in workspace "/Users/sarmadsohaib/AndroidStudioProjects/MealIn".
Hint: Inspect the owner with: agent-device device status --platform ios --udid 4E59DF84-C43F-4459-8A5B-CB52EFAD7531
```

The suggested status command replied: `` `device status` reads this machine's device claims, not those on the device's host, so it is not available through this command. Quote the DEVICE_IN_USE error instead. `` A second install returned the same `DEVICE_IN_USE` error. The other session was not closed. `simctl` was not used.

## Local choices

### Library versions

Why. Kotlin in `gradle/libs.versions.toml` is 2.4.21. The published releases that resolve with it are kotlinx-datetime 0.8.0, kotlinx-serialization 1.13.0, and Ktor 3.6.2. Serialization 1.13.0 is built with Kotlin 2.4.10 and reverts the 1.12.0 exception wrap. Ktor 3.6.2 is the current stable release and publishes `ktor-client-okhttp` and `ktor-client-darwin`. Datetime 0.8.0 is the current stable release. The serialization compiler plugin uses the Kotlin version already in the catalog, 2.4.21.

Other ways. Datetime 0.7.1 and 0.6.2. Serialization 1.12.0 and 1.11.0. Ktor 3.5.3 and 3.4.3.

### `runTest` uses kotlinx-coroutines-test 1.11.0

Why. The client call is a suspend function. `runBlocking` is not in coroutines `commonMain`, so `commonTest` cannot call it. Ktor 3.6.2 depends on `kotlinx-coroutines-core` 1.11.0 and does not bring `kotlinx-coroutines-test`. 1.11.0 matches that core version, and `runTest` is in its `commonMain`.

Other ways. coroutines-test 1.10.2. coroutines-test 1.9.0.

### The clock type is `kotlin.time.Clock`

Why. kotlinx-datetime 0.8.0 publishes `kotlinx.datetime.Clock` and `kotlinx.datetime.Instant` as deprecated aliases of `kotlin.time.Clock` and `kotlin.time.Instant`. `Clock.System` does not resolve through the alias. `SharedGraph` and `FixedClock` use `kotlin.time.Clock`. The app graphs pass `Clock.System`. Production code under `com.sarmad.mealin.seam` does not call it. `kotlinx-datetime` stays on the `commonMain` classpath because this task adds that version.

Other ways. Keep the deprecated alias and suppress the warning. `Clock.System` still does not resolve on the alias. Stay on datetime 0.7.1, where `kotlinx.datetime.Clock` was still its own type. 0.8.0 is the current stable release.

### The iOS io dispatcher is `Dispatchers.Default.limitedParallelism(64)`

Why. Android `Dispatchers.IO` compiles. On the iOS source set, coroutines 1.11.0 resolves `Dispatchers.IO` to an internal member and the compile fails with `Cannot access 'val IO: CoroutineDispatcher'`. The native `DefaultIoScheduler` in that version limits parallelism to 64. The iOS factory uses the public `limitedParallelism` API with that number. `Dispatchers.Main` on Darwin is the main queue and is passed through.

Other ways. Pass `Dispatchers.Default` with no limit. Suppress `INVISIBLE_REFERENCE` and call the internal `Dispatchers.IO`.

### The recorded JSON is quoted in the test

Why. `sharedLogic/src/commonTest/resources/seam/recorded.json` is the fixture, `{"label":"recorded","count":1}`. `commonTest` runs on the Android host and on the simulator. Reading that file from both needs a platform API or a new `expect`/`actual`. This task does not add an `expect`/`actual`. The test quotes the same JSON and `MockEngine` returns it for `https://example.test/recorded`. That URL is not a recipe, barcode, or recognizer endpoint. `body<RecordedSample>()` decodes it with kotlinx.serialization.

Other ways. `expect`/`actual` resource loading. Generate a Kotlin constant from the file in Gradle. The quote is the smaller change.

### `systemClock()` lives outside `com.sarmad.mealin.seam`

Why. Swift constructs `SharedGraph` and has to pass a clock. `SystemClockKt.systemClock()` is in `sharedLogic` `iosMain`, package `com.sarmad.mealin`, and returns `Clock.System`. The seam package does not call it. OkHttp and Darwin are functions on the Android and iOS source sets, not `expect`/`actual`. Each app graph calls its own function and passes the engine in.

Other ways. `expect`/`actual` for the engine and the clock. Call `Darwin.create()` from Swift. The Darwin type is not a Swift import. It is inside the `SharedLogic` framework.
