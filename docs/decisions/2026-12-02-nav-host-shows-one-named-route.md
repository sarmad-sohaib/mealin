# MealNavHost shows one named route

## Decision

`MealNavHost` shows one screen. The screen is a route name in that file. Water stays the start route. Each later Android screen adds one route name and the composable that collects that screen's store and passes intents to `apply`. The host does not use a navigation library.

## Why

`docs/examples/android-log-water.md` says `MealNavHost` is the start composable and has no navigation library. Task 018 adds onboarding beside water. A navigation library would be a second style and a dependency task 015 did not add. The host file is the single writer, so the route name lives there. `MealNavHost()` still shows water. Passing the onboarding route shows that screen.

## Other ways

- AndroidX Navigation. That is a second navigation style, and it is a dependency `androidApp` does not have.
- Compose every registered screen in one column. Opening the app would show water and onboarding together, so the start would no longer be one route.
- Replace the water screen with onboarding. The water route would leave the host.

## Stood on

- `docs/examples/android-log-water.md`
- `docs/PLAN.md` says later UI tasks add one route and then stop.
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`

## Supersedes

None.
