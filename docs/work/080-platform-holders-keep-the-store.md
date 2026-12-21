# 080 Platform holders keep the store

Task 071. Android keeps each screen store in a `ViewModel` and launches `apply` on `viewModelScope`. iOS keeps that store in an `@Observable` object held with `@State`, and that object collects `store.state`. A rotation does not build a second store and does not cancel an apply that is still running. The holders do not calculate calories, BMI, or a unit conversion, and they do not open a database.

## Committed

- `abeabab` The task is In progress. The decision records the `ViewModel` and the observable holder before the code.
- `9fdad63` The failing rotation test. The debug host parks `apply` on `rememberCoroutineScope`, so recreating the activity drops the store and the finished phase never shows.
- This commit puts the store in the holder. The same rotation test sees the finished phase.

## Checks

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest` is green. BUILD SUCCESSFUL in 4m 12s. The runner printed `Starting 35 tests` and `Finished 35 tests` on Pixel 6a - 17. The build exited 0.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 34 tests, 0 failures, 1119.463 seconds.

Two earlier iOS runs failed on taps that passed when those tests ran again, and the third full run was clean. Android and iOS did not run at the same time.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

`StoreHolder` is a `ViewModel`. `apply` launches on `viewModelScope` behind one mutex, so a caller that is cancelled does not cancel the job. `applyJoin` waits for that job. The navigation entry decorator list is the saveable decorator, then `rememberViewModelStoreNavEntryDecorator`. Tab screens create their holder inside the tab entry, so leaving that entry clears the store. Rotation keeps the selected tab with `rememberSaveable`, so the entry is not popped and the holder stays.

The installed flow's start, home, meal, and water stores are created on the activity, in `StartRoute`. Today, water, and a meal share that graph. A nested pop does not destroy them. Their navigation stacks keep Navigation 3's default decorator. Putting the view-model decorator on those inner stacks left the water Back button's semantics bounds at zero, so a tap missed a button that was on screen. The first-day journey already scrolls that Back control into view. The water journey does the same.

A saved goal return used to pop the progress stack again after rotation, because the surviving store still said the goal had returned. The screen records the session it already handled, and a later rotation stays on the personal page.

iOS `HeldStore` is `@MainActor` and `@Observable`. `@State` keeps the first object. `collect` starts one task. Fixture screens do not collect. The deployment target stays 18.2.

Journey checks that used to treat a rotation as a new store now read the screen that stayed up. The plan page still shows its budget. The add tab still shows the created food and meal. The recipe card still shows the saved calories. The progress personal page still shows the stored profile, and two Back steps return to the weight page.
