# Platform holders keep the store across a redraw

## Decision

The shared store stays the rules and the `StateFlow`. Android keeps that store in a `ViewModel` and launches `apply` in `viewModelScope`. iOS keeps that store in an `@Observable` object held with `@State`, and that object collects `store.state`.

The `ViewModel` and the `@Observable` object do not calculate calories, BMI, or unit conversions, and they do not open the database. `viewModelScope` is cancelled when the screen is popped, not when the phone rotates. The new Android composition collects the same `StateFlow`. An iOS rotation does not create a second store.

## Why

`rememberCoroutineScope` is cancelled when Compose leaves the tree. A rotation recreates the activity, so a search or a save in progress is cancelled and the new screen builds a new store. The same store instance has to outlive that redraw, and the job has to be a child of that instance's scope. `viewModelScope` is the Android scope that works that way. `@Observable` plus `@State` is the iOS holder, and the deployment target is 18.2.

## Other ways

- Leave `apply` on `rememberCoroutineScope`. Rotation keeps cancelling the work.
- Move the rules into the `ViewModel` and into the `@Observable` object. The same rules would be written twice, and `commonTest` would no longer be the only test of them.

## Stood on

- The person, on 2026-12-19: use `ViewModel` and `StateFlow` on Android, and `@Observable` on iOS.
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`. The store holds the state and the intents.
- `docs/decisions/2026-11-27-constructor-injection.md`. The store still takes its dependencies in the constructor.
- `docs/decisions/2026-11-28-skie-collects-the-store.md`. Swift can collect `store.state`.

## Supersedes

None.
