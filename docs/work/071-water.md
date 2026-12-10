# 071 Water

Task 042. From Today, open the water tracker. The nine containers are there. Logging one adds its amount. Water settings can edit a container. Back returns to Today. Restart. The amount and the edited container remain.

## Committed

- `048c6df` The failing journeys. Today still opens a water total and no container list in that commit.
- `8aac16a` The tracker, the container edit, and the stored amount on Today. The journey logs Small Glass and edits Travel Bottle.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest --offline --tests com.sarmad.mealin.water.WaterStoreTest --tests com.sarmad.mealin.water.WaterDatabaseTest` is green. BUILD SUCCESSFUL in 26s. The reports show `WaterStoreTest` 2 tests and `WaterDatabaseTest` 4 tests, 0 failures.

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 2m 37s. The runner printed `Starting 24 tests` and `Finished 24 tests` on Pixel 6a - 17. 0 skipped, 0 failed.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 24 tests, 0 failures, 578.385 seconds.

The green suites did not run at the same time. The Pixel suite finished before the iPhone suite started.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

Today already opened a water total. The tracker replaces that page. `today-page-water` / `todayPageWater` stays the stored millilitres, so an empty day still reads `0`. Logging uses the selected container. The selection starts at Small Glass, 250 ml. Water settings edits Travel Bottle to 810 ml. The consumed total stays 250 because the day's sum joins the current size of the logged container, and that container was not the one edited.

`WaterRepository` had no write for a container. `docs/decisions/2026-12-10-water-tracker-edits-a-container.md` adds `updateContainer` on the existing table. There is no new migration. `WaterStore` takes the repository interface. The screen sends the id, the name already on that container, and the millilitres the person typed. It does not convert a unit. A blank name, a size below 1, and a missing id are ignored.

`StartRoute` and both `StartScreen` files pass the store into Today, because that step is where the guest button lands, and those files are not under this task's Owns. The labels live in the app string files because strings stay in the apps. The older water route still opens onboarding, food, and bookmarks. Those controls sit below the nine containers, so those journeys scroll to them. Progress stays a later task.
