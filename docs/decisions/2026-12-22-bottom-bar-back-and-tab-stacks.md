# Bottom bar Back and tab stacks

## Decision

Android system Back on Activities, Add, Recipes, or Progress pops that tab's inner stack when the stack is not at its root. At the root of one of those tabs, Back selects Today. Only Back on Today, with Today's inner stack at its root, leaves the app.

Tapping the bottom-bar item that is already selected pops that tab to its root.

Each tab keeps the inner screen the person left, including a list, a recipe, Add detail, and settings. Android keeps that inner stack with a `SaveableStateHolder` keyed by the tab. iOS keeps it on the tab's `NavigationStack`.

iOS Back and the swipe pop only the current tab's stack. They do not change the selected tab.

While first run is unfinished, Android system Back sends `OnboardingIntent.Back`. That is the same previous-step action as the on-screen Back. After Today, Back does not return to the splash.

An iOS screen in a `NavigationStack` uses the system back button and the swipe. It does not also draw its own Back button. Journey tests tap the system back control. Tags on controls that stay keep the same names.

Page backgrounds draw under the system bars. iOS 26 can show Liquid Glass in the tab bar and the navigation bar. iOS 18 stays solid green.

## Why

Each home tab already has an official back stack, and each feature screen already has an inner stack. The bar still stores only the tab. System Back at a tab root leaves the app. Leaving a tab drops the inner screen. iOS draws a second Back button beside the system one. Opaque page backgrounds keep content out from under the bars, so iOS 26 cannot put Liquid Glass over that sheet.

## Other ways

- Handle Back only with the on-screen buttons. System Back would still leave the app from Activities, Add, Recipes, and Progress.
- Put every inner screen on the `HomePlaces` stack. The tab would restore, and each feature screen would lose the stack it already owns.

## Stood on

- `docs/decisions/2026-12-15-official-navigation-owns-the-back-stack.md`
- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/tasks/065-bottom-bar-back.md`
- https://github.com/sarmad-sohaib/mealin/issues/65

## Supersedes

None.
