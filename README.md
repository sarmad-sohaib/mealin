# MealIn

MealIn is the Android and iOS rewrite of CaloSync. The package is `com.sarmad.mealin`.

The steps match the live CaloSync path. The screens are new. A new install shows the splash logo, then the intro. Start now walks one profile screen, the goal pages, activity, meals per day, meal quality, predicted weight, and the plan, then Today. Continue as a guest sets a calorie target and opens Today. Home has five places: Today, Activities, Add, Recipes, and Progress.

Food search reads the imported catalog on the phone. A person's new meals, water, weight, activities, custom foods, and settings stay in a separate user database. This app does not import an existing CaloSync user's meals.

Left out: Remote Config, ads, Health Connect, HealthKit, paywalls, billing, reminders, push, analytics, and in-app update.

The product plan is [docs/product-plan.md](docs/product-plan.md). The research record of the original app is [docs/PLAN.md](docs/PLAN.md).

## Where the code lives

| Path | What it is |
| --- | --- |
| [sharedLogic](sharedLogic/src/commonMain/kotlin) | The rules, the stores, and the repository interfaces. Both phones call this. |
| [androidApp](androidApp/src/main/kotlin) | The Android UI. Jetpack Compose. |
| [iosApp](iosApp/iosApp) | The iOS UI. SwiftUI. |
| [catalog/catalog.db](catalog/catalog.db) | The read-only food catalog, copied into the app at launch. |

There is no `sharedUI` module. Compose is not shared with iOS.

## How a screen works

Each screen has one store in `sharedLogic`. The store holds immutable state and changes it only when the UI sends an intent. Android and iOS draw that state. They do not calculate calories, BMI, or unit conversions.

`ActivityStore` is the usual shape. It takes an `ActivityLogRepository` and a `Clock` in the constructor. The Android screen builds it with `remember` and reads `store.state` through `collectAsState()`. The iOS screen builds the same class in `init` and copies `store.state.value` into `@State` after each `apply`. A tap calls `apply` with an intent. The screen never opens the database itself.

There is no Hilt, Koin, or `ViewModel`. A store is the object that holds the screen state on both phones, so the same rules run in `commonTest`. The SQLDelight class that implements a repository is passed in from the app. `expect`/`actual` is used only to copy `catalog.db` out of the app bundle.

The first run is the exception. Profile, goal, activity, meals, diet, and the plan are one questionnaire, and the profile row is written once at the end. Those pages share `OnboardingStore`. That file also still contains an older pager, used by the water fixture. Read `ActivityStore` first. Read `OnboardingStore` when you are changing the first run.

After Today, Android opens screens with Navigation 3 (`NavDisplay` and `rememberNavBackStack`). iOS opens them with `NavigationStack`. The five home places stay on the Material short navigation bar and the system tab bar. System Back removes the last screen. Splash, intro, profile, and guest stay on `StartStore`. They are saved progress, not a stack you can pop back into.

## Data and network

| Store | Database |
| --- | --- |
| Food catalog | `catalog.db`, read only |
| Meals, weight, activity, settings, custom food, bookmarks | `user.db` |
| Water containers and logs | `water.db` |

`foodId` is a logical id. It is not a foreign key across those files. A logged meal keeps its own calorie snapshot. Custom food ids start at 100001.

Recipes come from Forkue. A barcode that is not in the catalog uses Open Food Facts. A food name is not searched on the network.

## Build and run

Android:

```
./gradlew :androidApp:assembleDebug
```

iOS: open [iosApp](iosApp) in Xcode and run the `iosApp` scheme.

Shared tests:

```
./gradlew :androidApp:testDebugUnitTest :sharedLogic:testAndroidHostTest
./gradlew :sharedLogic:iosSimulatorArm64Test
```

A screen or a journey is run on an emulator, the iOS Simulator, or a USB phone. Those tests check that a screen shows state and sends an intent. The calorie and unit math is tested once, in `sharedLogic`.

## Decisions and tasks

Architecture choices are files in [docs/decisions](docs/decisions). The index is [docs/decisions/INDEX.md](docs/decisions/INDEX.md). Read the decision before changing a schema, a module, a shared API, or how tests run.

Work is listed on [docs/BOARD.md](docs/BOARD.md). One task is one pull request. The task stays in progress until that pull request is merged.
