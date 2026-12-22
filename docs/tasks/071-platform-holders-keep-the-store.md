# 071 Platform holders keep the store alive across rotation

Status: In progress

Issue: https://github.com/sarmad-sohaib/mealin/issues/71

Depends: 050

Lane: Product

Migration queue: no

Owns:
  - `androidApp/src/main/kotlin/com/sarmad/mealin/`
  - `androidApp/build.gradle.kts`
  - `gradle/libs.versions.toml`
  - `iosApp/iosApp/`
  - `androidApp/src/androidTest/kotlin/com/sarmad/mealin/`
  - `androidApp/src/debug/kotlin/com/sarmad/mealin/hold/`
  - `androidApp/src/debug/AndroidManifest.xml`

Does not touch:
  - The rules inside a store. The store still exposes `StateFlow` and `apply`.
  - `catalog/catalog.db`
  - `Search.sq`. That is task 066.

Decisions:
  - `docs/decisions/2026-12-19-platform-holders-keep-the-store.md`
  - `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
  - `docs/decisions/2026-11-28-skie-collects-the-store.md`

Outcome:
Android screens stop launching `apply` with `rememberCoroutineScope`. A `ViewModel` holds the one store for that screen and launches `apply` in `viewModelScope`. After a rotation the same `ViewModel` is still there, the same `StateFlow` is collected, and an `apply` that was running runs to completion. `viewModelScope` is cancelled when the screen is popped.

iOS screens hold an `@Observable` object with `@State`. That object owns the store and collects `store.state`. A rotation does not create a second store. The view reads the observable state.

A screen test still shows state and sends an intent. A store test still uses a fake clock and does not construct a `ViewModel` or an `@Observable` object.

The pull request body and the commit that finishes the task each contain this line alone: `Closes #71`.

Done when:
  - The failing Android rotation test is committed before the production change. It starts an `apply` that has not finished, rotates, and still sees the finished state.
  - `./gradlew :androidApp:connectedDebugAndroidTest` is green on an emulator or a USB phone.
  - The iOS UI tests that cover a store-backed screen are green on the iOS Simulator or a USB iPhone.
  - The pull request is not opened until those commands are green.
  - The pull request body contains `Closes #71`.
  - Status stays In progress until the pull request is merged.

Out of scope:
  - Changing store rules.
  - The catalog search SQL.
  - Splitting `OnboardingStore`. That is task 070.
