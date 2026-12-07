# Water opens onboarding, food, and bookmarks

## Decision

The installed app still starts on Water, and it still shows one screen. The water screen has three controls: Onboarding, Food, and Bookmarks. Each control replaces the current screen. Onboarding collects the profile values and shows the calorie budget already on `OnboardingState`. Food searches the fixture banana and logs it. The calorie line is the snapshot `MealLogRepository` returned. When nothing is logged, the log control sends `FoodLogIntent.LogMeal` for the first hit with serving id 3 and quantity 1. Bookmarks send `BookmarkIntent.Bookmark` for recipe 42 with the title `Listed oats` when no row is open, then a local recipe client returns the oat detail. The stub title is on screen before that detail. Once a row is open, the screen still draws that row. The recipe and barcode engines on the network are not called.

## Why

The journey tasks stop when a screen cannot be reached without a production change, and they are not allowed to edit production code. The screens existed only as routes nothing opened, behind empty repositories. A let's go then had no pull request to open.

## Other ways

- Keep the journeys blocked and write no pull request. That is what the last let's go did.
- Launch each screen with a test-only activity. Those activities are not the installed app.

## Stood on

- `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`
- `docs/tasks/032a-android-journeys.md`
- `docs/tasks/032b-ios-journeys.md`
- The user asked on 2026-12-07 to fix the missing journey pull requests.

## Supersedes

`docs/decisions/2026-12-05-food-row-shows-logged-calories.md` said the log control does nothing when `logged` is null. This file replaces that sentence. The row still shows `logged.calories` when the food ids match.

`docs/decisions/2026-12-06-bookmark-screen-shows-the-opened-row.md` said there is no control when `opened` is null. This file replaces that sentence. The screen still draws the opened row.
