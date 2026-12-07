# CaloSync first-run path

Read from CalorieCounter on 2026-12-07. This is the shipping Android app, package `com.qg.caloriecounter`. The file records the screens a new install actually opens, what each one shows, and what it writes. MealIn keeps this order and this information. The visuals are new. Ads, the paywall, and the notification screen are not built.

Source files live under `CalorieCounter/app/src/main/java/com/qg/caloriecounter/presentation/screen/`.

## What the code actually opens

Splash decides with `IS_FIRST_LAUNCH`.

1. Splash. Logo only. The photo, the tag line, and Get started are `gone` in `fragment_start.xml`. The button handler exists, and the visible screen is the logo while a timer runs. That timer exists to show an ad. MealIn shows the logo and continues. It does not wait.
2. Language, only on a first launch when CaloSync's remote flag and ads would have shown it. Done saves the locale and opens intro. Opened later from Settings, Done only pops back. MealIn does not put this screen on the first-run path. Language stays in Settings.
3. Intro. Lottie `raw/ai_bubblu`. Title "Welcome!". Subtitle "I am your personal coach. Here are some questions to tailor a personalized plan for you." The words "personalized plan" are green `#22C55E`. Primary button "START NOW", fill `#01493E`. Secondary "Continue as a Guest" on a surface card, label `#6E7C7F`. Back does nothing.

Start now opens the Part 1 title. Continue as a guest opens the guest calorie screen and never sees the rest of onboarding.

A later launch with a saved profile opens Today. CaloSync inserts a paywall before Today for a returning free user. MealIn does not.

## Part titles

`StarterAnimationFragment` is a full-screen card with no button. "PART N" slides in, then an arrow and the title. It holds, slides out, and the next screen replaces it after about 3.2 seconds. Back is not offered. The four titles:

| After | Label | Title |
| --- | --- | --- |
| Intro, Start now | PART 1 | KNOW YOUR BODY |
| Profile, Next | PART 2 | GOAL & FOCUS |
| Goal host, Next | PART 3 | FITNESS AND DIET |
| Activity host, Next | PART 4, or PART 3 when the goal is maintain | GET YOUR PLAN |

Maintain uses the Part 3 label on the last card because CaloSync treats that path as one part shorter. The last card still opens the plan progress screen.

## Part 1, profile

`PersonDetailOnboardFragment`. One screen, not a pager.

Title "Set up your profile details". Subtitle "We use this information to calculate basal metabolic rate". Four surface cards, each with an icon, a grey label, a value, and a pen:

- Gender. Icon `ic_gender`. Default label Male. Opens a gender sheet. Writes `user.gender`.
- Age. Icon `ic_age`. Default "26 years" when age is empty. The sheet picks a birth year. Age is the current year minus that year. Writes `user.age`.
- Height. Icon `ic_height`. Empty height becomes 175 cm, or 162 cm when gender is female. Sheet is centimetres or feet and inches. Writes `user.height` in centimetres and `userPreferences.heightUnit`.
- Weight. Icon `ic_weight_onboard`. Empty weight becomes 172 lb, or 139 lb when gender is female. Sheet is pounds or kilograms. The stored weight is pounds. Writes `weightLog.weight` and `userPreferences.weightUnit`.

Next is always enabled. It does not save the database yet. It opens the Part 2 title.

This screen replaced the older pager. `OnBoardingHostFragment` (gender, age, height, weight, trust, one page each) is still in the project. Splash, language, and intro do not navigate to it. Trust is not on the live path. MealIn does not build that pager.

## Part 2, goal

`OnBoardingHostFragment2`. Swipe is off. A top progress bar and a back arrow. Next is hidden until a goal is chosen. The live pages, in order:

1. "What's your main goal?" Three cards in `GoalAdapter`, slide-in list. Each card is a title, a one-line insight from age, weight, and height, and a full-body illustration. Male art: `image_weight_loose`, `image_weight_gain`, `image_get_shape`. Female art: `image_weight_lose_female`, `image_weight_gain_female`, `image_get_shape_female`. The three goals are Lose Weight, Gain Weight, and Get in Shape. Get in Shape stores `MaintainWeight` and sets the target weight to the current weight. Changing goal recomputes a suggested target. The suggestion uses a fixed height (175 cm male, 162 cm female) and a center BMI of 21.7. Lose aims at that center or 2 kg under the current weight. Gain aims at that center or 2 kg over. Maintain keeps the current weight.

2. "What is your target weight?" The word "target" is green. A small lb/kg switch. A large weight, and a ruler. Current weight is shown beside it with a double arrow.

3. "How fast you want to reach your goal?" A lb/kg switch, the weekly rate in the primary color, a turtle (`ic_turtle`) at the slow end and a rabbit (`ic_rabbit`) at the fast end, and a seek bar. The rate is `pacePerWeek`, stored in pounds per week. This value is held on the onboarding view model. It is not its own database column. It feeds the target date and the calorie budget.

4. "It's totally achievable!" Then a line such as "Lose 3 kg by Jun 6". A chart (`raw` graph animation) shows today's weight and the target weight. This page writes `weightGoal.calorieBudget` from the pace. The budget rule is the one already in `sharedLogic` `calorieBudget`: Mifflin-St Jeor, times 1.55, then the daily deficit or surplus from the weekly pace. The screen shows the stored number. It does not calculate it.

`WeightGoalStep2Fragment` (the "lose 2x" page) is not in this pager.

Maintain weight: the first Next leaves this host immediately. Target weight, pace, and the achievable page are not shown. The host writes an activity-level log whose text is "Moderately Active", once, so a later screen still has a level. It then opens the Part 3 title. It does not skip the activity screens.

Back from the pace page jumps to the main goal, skipping the target page. That is a quirk of this host. MealIn goes back one page.

Changing the goal later from Progress opens this same host with `setGoal` set. That flag is for the return path. The pages are the same.

## Part 3, fitness and diet

`OnBoardingHostFragment3`. Swipe is off. Progress bar, back, Next. The live pages:

1. Activity. Title from the activity strings. A slider, four stops. Lotties `raw/activity_level_1`, `activity_level_2`, `activity_level_4`, `activity_level_3`, in that order. Default stop is Moderately Active.

   | Stop | Title | Stored value | Copy |
   | --- | --- | --- | --- |
   | 1 | Sedentary | `MOSTLY_SEATED` | I seldom exercise and spend most of my time sitting. |
   | 2 | Lightly Active | `LIGHTLY_ACTIVE` | I do some light physical activity during the day, like walking or doing household tasks. |
   | 3 | Moderately Active | `MODERATE_ACTIVE` | I engage in regular physical activity or exercise a few times a week. |
   | 4 | Highly Active | `MOSTLY_WALKING` | I do intense exercise or have a physically demanding job most days of the week. |

   Leaving the page writes an `ActivityLevelLog` with the visible title. `weightGoal.activityLevel` holds the enum name. Water uses this level. The calorie budget's 1.55 factor does not change with the stop.

2. Meals per day. "How many meals do you have per day?" Slider from less to more. Four pictures: `ic_2_plates`, `ic_3_plates`, `ic_4_plates`, `ic_5_plates`. The value line is "N Meals / Day". Default is 3 meals: "Breakfast, Lunch, Dinner". The other stops are 2 ("Breakfast, Dinner"), 4 ("Breakfast, Lunch, Dinner, Snack"), and 5 ("Breakfast, Lunch, Dinner, 2 Snacks"). `mealsPerDay` stays on the view model. It changes the predicted date. It is not a database column. It is cleared when the plan result button is pressed.

3. Meal quality. "What best describes the quality of your meals?" Slider of five, low to high. A circular progress bar, gradient `#9AEDEA` to `#01E785`. Default is the middle, Balanced-ish.

   | Stop | Title | Value | Icon |
   | --- | --- | --- | --- |
   | 1 | Highly Processed | `HIGHLY_PROCESSED` | `ic_processed` |
   | 2 | Mostly Unhealthy | `MOSTLY_UNHEALTHY` | `ic_unhealthy` |
   | 3 | Balanced-ish | `BALANCED_ISH` | `ic_balanced` |
   | 4 | Clean Eating | `CLEAN_EATING` | `ic_clean_eating` |
   | 5 | Optimized Nutrition | `OPTIMIZE` | `ic_nutritation` |

   `dietQuality` stays on the view model for the predicted date, then is cleared on the plan button. It is not saved.

4. Predicted weight. Shown unless the goal is maintain. The page adjusts the target date from pace, meals per day, diet quality, and activity, then shows how many days early that is. "N days" is green. A chart shows today's weight and the target weight. The adjusted date is written to `weightGoal.targetDate` as `yyyyMMdd`.

`StartedSeeingResultFragment` is constructed and never added to the pager. The button labels "Let's crush it!" and "I'm ready!" belong to pages this host does not show. MealIn does not build that page.

Next on the last page opens the Part 4 title. CaloSync asks for notification permission on the way, and may show an interstitial. MealIn does not.

## Part 4, the plan

`CreatingPlanProgressFragment`. White screen. No back. A progress bar runs to 100 percent. Three beats, about two seconds each:

1. Lottie `raw/creating_plan_1`. Thumbs-up icon. "500K+". "User's Choice". Wheat lotties on the sides. Caption "Generating your personal plan…".
2. Lottie `raw/creating_plan_2`. "24/7". "AI Nutritionist". "Personalized Support".
3. Lottie `raw/creating_plan_3`. "4.5+". "Highly Rated", with `ic_stars_high_rated`.

On maintain, this screen also sets the water target and a target date four weeks out.

Then `CreatingPlanFinalFragment`. This is the first place the first-run path writes the database, on a background thread:

- user: gender, age, height in centimetres
- preferences: units, water target in millilitres
- weight goal: goal name, target weight in pounds, activity level, calorie budget, target date
- weight log: current weight in pounds

Water is `weightKg * 35` for male and `* 30` for female, times 1.0, 1.1, 1.2, or 1.3 for the four activity levels, clamped to 1500–4000. That rule is already in `OnboardingStore`.

The screen shows:

- "You will reach", then the same kind of chart as the achievable page. Maintain says the shape gets better. Lose and gain show current weight and target weight, today, and the end date.
- Four facts: goal, calorie budget in kcal, duration in weeks, water in ml. Icons `ic_goal`, `ic_fire_budget`, `ic_duration`, `ic_water_drop`.
- A person image. Male `image_male` on `#F5FAFE`. Female `image_female` on `#FFF5F8`.

CaloSync continues with a free-versus-premium list, review cards, and "GET MY PLAN" opening a paywall. MealIn keeps the reach chart and the four facts. The button opens Today. The premium list, the reviews, and the paywall are not built.

`IS_FIRST_LAUNCH` becomes false on this screen, before the button. A force-stop after the plan is written and before the button still counts as a finished profile: the next open is Today.

`OnBoardingHostFragment4` (three yes/no cards, `image_male_1_onboard4` through `image_female_3_onboard4`) is not opened. The Part 4 title goes straight to plan progress. Reviews are not opened. MealIn does not build those screens.

## Guest

"What's your daily calories goal?" Three presets: Low 1800, Medium 2200, High 2400. Plus and minus move by 100, from 1200 to 6000. The line under the number changes with the range: through 2199 it talks about losing, 2200–2399 about maintaining, 2400 and up about gaining. Let's go writes the user, the preferences, and a weight goal whose calorie budget is that number and whose target weight is 0. It does not write a weight log. It opens Today.

## What is held, and where

| Fact | Where it lives after the plan | Unit |
| --- | --- | --- |
| Gender, age, height | user row | height in centimetres |
| Weight unit, height unit, water target | preferences | water in millilitres |
| Goal, target weight, activity, calorie budget, target date | weight goal | weight in pounds, date as `yyyyMMdd` |
| Current weight | weight log | pounds |
| Pace, meals per day, diet quality | memory until the plan button | used to pick the date and the budget, then dropped |

Nothing is written on the profile screen or the goal pages except the in-memory view model, until the plan screen. The activity log is the exception: it is inserted when the activity page pauses, and again for maintain on the goal host.
