# MealIn product plan

Saved 2026-12-07. This is the plan for the app. `docs/PLAN.md` stays the research record of CaloSync. Agents pick work from `docs/BOARD.md` and `docs/tasks/`.

## Product

MealIn is CaloSync for Android and iOS. The functions match. The screens are new.

The food catalog from CaloSync is already imported. It is `catalog/catalog.db`. Search reads that file on the phone. A food name is not searched on the network.

The app keeps a person's new logs in its own user database: meals, water, weight, activities, custom foods, custom meals, bookmarks, and settings. This plan does not copy an existing CaloSync user's meals off their phone. That is a different import. It is not a task until you add it.

Left out: Remote Config, ads, Health Connect, HealthKit, paywalls, billing, CaloSync Pro, reminders, push, analytics, and in-app update. The premium screens and the empty AI coach screen stay out.

## Design

One product, two platform toolkits. The color is green on both. The deep green is `#01493E`. The bright green is `#22C55E`. The number that matters uses the bright green. The primary action uses the deep green.

The order of screens matches the live CaloSync path in `docs/calosync-onboarding.md`. A new install shows the splash logo, then the intro. Language is not in that path. Start now walks Part 1 through Part 4: one profile screen, the goal pages, activity, meals per day, meal quality, predicted weight, the plan progress, and the plan result, then Today. Continue as a guest sets a calorie target and opens Today. Home has five places: Today, Activities, Add, Recipes, and Progress. Today is the day strip, the calorie dashboard, breakfast, lunch, dinner, snacks, water, and the weight chart. It opens water, a meal, settings, Add, and a weigh-in. Add opens search, food detail, create food, create meal, barcode, camera, and describe. Progress opens weight, goal, and personal info. Settings opens personal info, language, height unit, weight unit, water settings, weight settings, and dark mode. Paywall, ads, the notification-permission screen, the Health Connect card, the old body pager, and the trust step are not part of this flow.

Both phones show the same steps in that order. Names match. A meal logged on Android is the same meal on iOS. The visuals are new. The paths are CaloSync's.

Motion is part of the product. A screen change, a tab change, a list appearing, a button press, the calorie ring, and the plan progress all animate. The motion stays smooth. Database work does not run on the frame that draws the animation. When the system setting asks for less motion, the app uses a short fade instead of the large moves.

Android uses Material 3 Expressive with that green scheme: Material color roles, shape, the expressive components Google documents, and the shared-axis and container-transform motion those guidelines describe. The screens have hierarchy, spacing, and empty states.

iOS 26 and later uses SwiftUI Liquid Glass: translucent materials, the glass tab bar and toolbars, and the green tint in the glass. iOS versions before 26 use a normal green SwiftUI interface: solid green actions, green accents, system backgrounds, and no Liquid Glass. Both follow Apple's Human Interface Guidelines: navigation stacks, system type, safe areas, and SF Symbols. iOS does not reuse Android widgets, and Android does not reuse SwiftUI controls.

CaloSync's XML layouts are not copied.

A task that edits a screen brings that screen up to this bar. A later task does not leave the old test layout in place.

## Architecture

`sharedLogic` holds the rules, the stores, and the repository interfaces. It does not import Android or iOS UI.

A store takes interfaces in its constructor. It does not construct SQLDelight, Ktor, or a camera.

`androidApp` is Jetpack Compose. It draws state and sends intents. It does not calculate calories, BMI, or unit conversions.

`iosApp` is SwiftUI. It draws state and sends intents. It does not calculate those either.

Opening files, SQLite, the camera, and the barcode scanner stays in the platform app, behind the interfaces the stores already use. `expect`/`actual` stays limited to copying `catalog.db`.

Recipes do not use the CaloSync host. Before task 048 starts, we pick an open-source recipe API. The agent does not choose that API on its own, and it does not call `https://api.quantumgrove.tech:8002`. A barcode that is not in the catalog uses Open Food Facts, which the shared resolver already calls. The camera slice reads the recognizer call in CalorieCounter and uses that same contract. If that call needs a key, the agent stops and asks. It does not invent a key.

## How an agent works

There is no "let's go" chunk. The board is the list.

- **Done.** Merged to `master`, and the task's checks were green.
- **In progress.** Started, and not merged. A branch or an open pull request is In progress until it is on `master`.
- **Ready.** Not started. Every dependency is Done.
- **Blocked.** A dependency is not Done.

When you ask to build or continue, the agent reads the board and takes the one Ready task with the lowest number. It does not take a second task. It does not start a Blocked task.

If a pull request is open and this chat did not open it, the agent reviews that pull request and does not start a task.

The author sets the task to In progress at the start. It stays In progress through the pull request. The author does not mark it Done and does not merge their own pull request.

## Tests before a pull request

Test first. The failing test is committed before the production change. The commits are not squashed.

The pull request stays closed until every command in the task's Done when list is green on this machine. A screen or a journey runs on an emulator, the iOS Simulator, or a USB phone. A unit test alone does not pass a screen.

GitHub checks must be green before merge. A macOS job that never got a runner is rerun. It is not a product failure.

No Firebase App Distribution. No TestFlight.

## Steps

Each step is one task, one branch, and one pull request. Both phones are in the same task. The test walks the same path CaloSync walks. The screens use the new UI.

1. **033 Open the databases.** The installed app opens `catalog.db` and the user database. Search for banana returns the real catalog food. A water log is still there after the app is opened again.
2. **034 First launch and return.** Splash, then intro. Language is not on this path. Start now opens the Part 1 title. Continue as a guest sets a calorie target and opens Today. An install that already has a profile opens Today.
3. **035 Profile.** One screen: gender, age, height, and current weight, with the CaloSync defaults. Next opens the Part 2 title. There is no trust step and no five-page body pager.
4. **036 Goal.** Main goal, target weight, how fast, then the achievable step. Maintain weight skips those three pages and still continues. Next opens the Part 3 title.
5. **037 Activity and plan.** Activity level, meals per day, meal quality, then predicted weight. Maintain skips predicted weight. The Part 4 title, the three-beat plan progress, and the plan result follow. The result shows the reach chart, the goal, the calorie budget, the duration, and the water target, then opens Today. No paywall, ad, review list, or notification screen.
6. **038 The five tabs.** Today, Activities, Add, Recipes, Progress. Add is the center action. Each tab opens and the person can come back.
7. **039 Today.** The day strip, eaten, burned, and remaining, then breakfast, lunch, dinner, and snacks, then water, then the weight chart with weigh-in. From Today: water, a meal row, settings, Add, and weigh-in. No Health Connect card and no premium card.
8. **040 Add food.** Search the catalog. Tabs for All, My foods, My meals, Scanned, and Described. Pick a meal type. Open the food, then log it. Today shows the stored calories.
9. **041 Meal detail.** Open a logged meal from Today. See the foods. Change or remove one. Today updates. Restart. The edit remains.
10. **042 Water.** From Today, open the water tracker. Log with a container. Open water settings and edit a container. Restart. The amount remains.
11. **043 Progress.** The Progress tab shows weight. Log a weight. Open weight settings, change the goal through the goal steps, and open personal info.
12. **044 Activities.** The Activities tab shows today. Open the activity list, log one, and see the burn on Today after a restart.
13. **045 Create food and create meal.** From Add, create a food and a meal. They appear under My foods and My meals after a restart.
14. **046 Barcode.** From Add, scan. A catalog hit opens that food and does not use the network. A miss uses Open Food Facts, then the result can be logged.
15. **047 Camera and describe.** From Add, open the camera, describe a meal, and see the recognizer result. The result can be logged. The screen does not compute calories.
16. **048 Recipes.** The Recipes tab lists, opens See all, opens a recipe, and bookmarks it. The stub shows before the detail. This task waits until an open-source recipe API is chosen. The CaloSync host is not used.
17. **049 Settings.** From Today: personal info, language, height unit, weight unit, water settings, weight settings, and dark mode. A change is still there after a restart, and the other screens show it.
18. **050 The first day.** Splash, intro, profile, goal, activity, meals, meal quality, the plan, Today, add a catalog food, log water. Restart. The budget, the meal, and the water are still there. Language is not in this walk.

## Confirm before 033 starts

These are the choices this plan is using. Correct them before the first task if they are wrong.

- Offline search imports `catalog/catalog.db` only. It does not import a person's existing CaloSync meals.
- One Ready task at a time. You ask to build or continue. The words "let's go" do not start a chunk. If you say them, the agent asks whether you want the next Ready task.
- A different session reviews and merges. The author stops when the pull request is open and the local tests are green.
- Recipes wait for an open-source API chosen later. The CaloSync host is not used.
- Language is not part of the first-run path. It stays in Settings.
- The color is green. Android is Material 3 Expressive. iOS 26 and later is Liquid Glass. Earlier iOS is solid green SwiftUI. Motion is on every screen change, and it yields when the system asks for less motion.
