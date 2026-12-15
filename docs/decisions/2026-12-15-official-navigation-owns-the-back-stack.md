# Official navigation owns the back stack

## Decision

Android uses Navigation 3. `NavDisplay` and `rememberNavBackStack` are the only way a screen opens another screen. The system Back button removes the last screen.

iOS uses `NavigationStack`. The system Back button and the swipe remove the last screen. The five home places stay on the system `TabView`.

The first-run steps stay on `StartStore`. Splash, intro, profile, guest, and Today are saved progress. They are not a browse stack. After Today, every opened screen is on the official back stack: water, a meal, settings and its pages, weigh-in, add food and its pages, activities, and progress.

One screen is still visible at a time. There is still no second navigation style.

## Why

The host kept one variable for the current screen. Opening water, a meal, or a settings page replaced that variable. The system Back control left the app. Navigation 3 and `NavigationStack` are the platform navigation tools, and each one keeps the screens the person opened.

## Other ways

- Keep the single current-screen variable and handle Back in each screen. The system Back control would still need a second path, and the two paths can disagree.
- AndroidX Navigation 2 `NavHost`. It is an older library. Navigation 3 is the Compose navigation library with an explicit back stack.

## Stood on

- The person, on 2026-12-15: the whole app must use the official navigation tools, with a back stack.
- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`. One screen is visible at a time. The person can leave the start screen.
- Android Developers, Navigation 3 get started, 2026-12-02: `rememberNavBackStack` and `NavDisplay`.
- SwiftUI `NavigationStack` and `TabView`.

## Supersedes

`docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`
