# Profile is one onboarding step

## Decision

After the Part 1 title, one screen shows gender, age, height, and current weight. `StartStore` stays on Part 1. `StartScreen` draws `ProfileScreen` while that step is showing. The title holds for 3.2 seconds, then the form replaces it. On Android that wait runs off the UI dispatcher, so a Compose test clock does not skip the title, and it starts once the main thread can draw the title. The splash uses that same wait, `delayAfterTheScreenIsUp`, in `androidApp/src/main/kotlin/com/sarmad/mealin/start/VisibleBeat.kt`. iOS waits the same 3.2 seconds from the moment the title is on screen. Reduced motion still waits, and only the slide is shortened. Next is not on the title.

The answers live on `OnboardingStore`. The profile path constructs it with `opening` `Body`. The pager path keeps the default opening, `Gender`, and its Next still walks gender, age, height, weight, goal, activity, units, and weeks. `Body` and `PartTwo` are not in that list. The water journey still uses the pager screen. That screen gains empty branches for the two new steps and does not draw this form.

A `Body` store starts at gender `MALE`, age 26, height 175 centimetres, weight 172 pounds, height unit `cm`, and weight unit `lb`. `SetGender` to `FEMALE` changes an unpicked height to 162 centimetres and an unpicked weight to 139 pounds. `MALE` restores 175 and 172. A `SetHeight` or a profile `SetWeightLb` / `SetWeightKg` marks that value as picked, and a later gender change leaves the picked value. The pager opening does not apply these defaults or this swap.

The clock is a constructor argument. Age is clamped to 12 through the clock's UTC year minus 1926. That is the birth-year wheel from 1926 through the year the person turns 12. The screen shows the age, because that wheel's label is the age. Height is stored in centimetres and clamped to 120 through 250 on the profile opening. `profileHeightChoices` is the feet-and-inches list from 3'11" through 8'2". `steppedProfileHeight` moves one centimetre when the unit is not `ft`, and one pair on that list when the unit is `ft`. The store publishes `heightFeet` and `heightInches` with the existing `cmToFeetInch`. Weight is stored in pounds. On the profile opening, `SetWeightLb` clamps the pounds to 30 through 600 and sets the unit to `lb`. `SetWeightKg` clamps the kilograms to that same range, stores `kgToLbs`, and sets the unit to `kg`. The pager `SetWeightKg` still only stores the kilogram float the water target already uses. `displayedWeightKg` is `lbsToKg` of the stored pounds. The screen places these numbers and the unit codes in its own strings. It does not convert.

The unit control sends `SetUnits` with the chosen height or weight code and water unit `ml`. This screen does not collect water. The open sheet is view state. Confirming sends `SetGender`, `SetAge`, `SetHeight`, `SetWeightLb`, `SetWeightKg`, or `SetUnits`. There is no new intent.

Next from `Body` publishes `PartTwo` and does not call `insertProfile`. `saved` stays false. `profile()` stays null. The Part 2 title is PART 2 and GOAL & FOCUS. It does not open a goal page. The screen does not show a trust step. Goal pages are task 036.

Copy for the form and the Part 2 title lives in `androidApp/src/main/res/values/strings_onboarding.xml` and in the profile keys of `iosApp/iosApp/Localizable.strings`. The Part 1 words stay the start-screen strings. The store and `OnboardingStoreTest` live in `sharedLogic`. `OnboardingStore` now takes a `Clock`. `MealNavHost`, `makeOnboardingStore`, and the store test pass one. The fixture store stays on `Gender`. `fedOnboardingState` copies the new fields from the current state. `StartRoute` builds the `Body` store and passes it into `StartScreen`.

## Why

CaloSync's live path is one profile screen, not the old pager and not the trust step. The numbers, the units, and the fact that Next does not write the database are one rule, so they belong on the onboarding store and in `commonTest`. The apps already own the sentences and the widgets. The start store still stops on Part 1, which is the decision that shipped the title.

## Other ways

- Add a second profile store. Gender, age, height, and weight would then exist twice, and the water journey's pager would not be the store the task says holds these answers.
- Keep the Part 1 title and open the five-page body pager, including trust. CaloSync replaced that pager with this screen, and the product plan leaves trust off the path.

## Stood on

- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/decisions/2026-12-07-first-launch-is-a-start-store.md`. `StartStore` does not leave Part 1.
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`
- `docs/decisions/2026-11-27-constructor-injection.md`
- `docs/calosync-onboarding.md`. One profile screen, the defaults, the pickers, Next opening Part 2, and no database write on this screen.
- `docs/product-plan.md` step 035.

## Supersedes

None.
