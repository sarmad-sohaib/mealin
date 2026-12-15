# The installed apps are the CaloSync product

## Decision

MealIn is the CaloSync rewrite. Android and iOS each open as one app the person can use from the first screen to the last. The app copies `catalog.db`, opens the user database, and keeps what the person logs. The screen order follows the live CaloSync path, recorded in `docs/calosync-onboarding.md`. A new install goes through the splash logo and intro. Language is not on that path. It stays in Settings. Start now walks one profile screen, the goal pages, activity, meals per day, meal quality, predicted weight, and the plan, then Today. Continue as a guest sets a calorie target and opens Today. The old five-page body pager and the trust step are not in that path. Home has Today, Activities, Add, Recipes, and Progress. Those screens open the same destinations CaloSync opens. Paywall, ads, and the notification-permission screen are not in the flow. One screen is visible at a time. The screens use the stores already in `:sharedLogic`. The UI is new, and the color is green. Android is Material 3 Expressive. iOS 26 and later is SwiftUI Liquid Glass. Earlier iOS is solid green SwiftUI, without Liquid Glass. Motion is part of every screen. The same steps stay in the same order. The old CaloSync layouts are not copied.

The food catalog from CaloSync is imported into the app. Search reads that database on the device. It does not call the network for a food name.

Left out: ads, Health Connect, HealthKit, paywalls, billing, CaloSync Pro, Remote Config, water reminders, push notifications, analytics, and in-app update. The premium screens and the empty AI coach screen stay out with those. Remote search by food name stays out because the imported catalog is the search.

## Why

The task list built each rule and each screen on its own. The phone still opens Water on stand-in data, and most screens cannot be reached. The person asked for CaloSync's product behavior, with a new UI, and with Remote Config and the other extras left out.

## Other ways

- Keep the finished task list as the end of the project. The phone would keep opening one stand-in screen.
- Copy CaloSync's XML layouts into Compose and SwiftUI. The behavior would match, and the UI would be the old one.

## Stood on

- `docs/decisions/2026-11-27-no-store-and-health-services.md`
- `docs/decisions/2026-11-27-offline-catalog-and-logs.md`
- `docs/PLAN.md` product list
- The person, on 2026-12-07: a full CaloSync clone, new UI on Android and iOS, Remote Config and the other extras left out
- The person, on 2026-12-07: green on both phones, Material 3 Expressive on Android, Liquid Glass on current iOS, solid green SwiftUI on older iOS, and smooth motion throughout
- `docs/calosync-onboarding.md`, read from the shipping CalorieCounter screens on 2026-12-07

## Supersedes

`docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`. One screen is still visible at a time. The back stack is `docs/decisions/2026-12-15-official-navigation-owns-the-back-stack.md`. The person can leave the start screen. Water is no longer the only screen the installed app can show.
