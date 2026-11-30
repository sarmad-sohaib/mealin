# Tests run on emulators and phones, not on TestFlight

## Decision

MealIn does not use Firebase App Distribution or TestFlight. No build is uploaded to a store or a tester service. Shared rules, screen tests, and integration journeys are tests in this repo. Android UI and journeys run on an emulator or a USB phone. iOS UI and journeys run on the iOS Simulator or a USB iPhone. A screen is not done when the only green test is a JVM unit test.

## Why

The confidence has to be in the codebase before a person installs a build. A store upload is a distribution channel, and this project is not using one. An emulator or a phone runs the same UI and journey tests an agent can re-run from the repo.

## Other ways

- Upload each app change to Firebase App Distribution and TestFlight. Testers install from those services, and the repo tests stop at the JVM.
- Click through the app by hand and skip automated UI tests. A person can see the screen, and the next session cannot re-run that check.

## Stood on

- The user rejected TestFlight and Firebase App Distribution on 2026-11-30.
- `docs/tasks/032a-android-journeys.md` already runs `connectedDebugAndroidTest` on a device or emulator.
- `docs/tasks/015-android-water-screen.md` and `docs/tasks/016-ios-water-screen.md` are the first screens, and they now require the same kind of device run.
- `docs/decisions/2026-11-27-no-store-and-health-services.md` already keeps the Firebase product SDK out of the app.

## Supersedes

The upload step in `docs/decisions/2026-11-27-team-loop.md`. The pull request, the separate review, and the question to the user when a fact is missing stay in that file.
