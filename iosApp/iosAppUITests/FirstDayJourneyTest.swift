import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The budget, the meal, and the water on screen are already stored.
// This test does not subtract calories or add a container size.

final class FirstDayJourneyTest: XCTestCase {
    private let mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"

    func testFirstDayKeepsTheBudgetMealAndWater() {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchEnvironment["MEALIN_UI_TEST"] = "1"
        app.launch()

        XCTAssertTrue(app.staticTexts["startSplash"].waitForExistence(timeout: 8))
        XCTAssertTrue(app.staticTexts["startWelcome"].waitForExistence(timeout: 15))
        XCTAssertTrue(app.buttons["startStartNow"].exists)
        XCTAssertTrue(app.buttons["startGuest"].exists)
        XCTAssertFalse(app.staticTexts["Language"].exists)

        app.buttons["startStartNow"].tap()
        let profile = app.staticTexts["profileTitle"]
        if !profile.waitForExistence(timeout: 8), app.buttons["startStartNow"].exists {
            app.buttons["startStartNow"].tap()
        }
        XCTAssertTrue(profile.waitForExistence(timeout: 12))
        XCTAssertEqual(profile.label, "Set up your profile details")
        XCTAssertFalse(app.staticTexts["startGuestTitle"].exists)
        XCTAssertFalse(app.staticTexts["Language"].exists)
        XCTAssertEqual(app.staticTexts["profileGender"].label, "Male")
        app.buttons["profileNext"].tap()

        let partTwo = app.staticTexts["profilePart"]
        XCTAssertTrue(partTwo.waitForExistence(timeout: 8))
        XCTAssertEqual(partTwo.label, "PART 2")
        let goal = app.staticTexts["goalTitle"]
        XCTAssertTrue(goal.waitForExistence(timeout: 12))
        XCTAssertEqual(goal.label, "What's your main goal?")
        XCTAssertFalse(app.staticTexts["profilePart"].exists)
        app.buttons["goalLose"].tap()
        XCTAssertTrue(app.buttons["goalNext"].waitForExistence(timeout: 8))
        app.buttons["goalNext"].tap()

        let target = app.staticTexts["goalTargetTitle"]
        XCTAssertTrue(target.waitForExistence(timeout: 8))
        XCTAssertEqual(target.label, "What is your target weight?")
        app.buttons["goalNext"].tap()

        let pace = app.staticTexts["goalPaceTitle"]
        XCTAssertTrue(pace.waitForExistence(timeout: 8))
        XCTAssertEqual(pace.label, "How fast you want to reach your goal?")
        app.buttons["goalNext"].tap()

        XCTAssertTrue(app.staticTexts["goalAchievable"].waitForExistence(timeout: 8))
        app.buttons["goalNext"].tap()

        let partThree = app.staticTexts["goalPart"]
        XCTAssertTrue(partThree.waitForExistence(timeout: 8))
        XCTAssertEqual(partThree.label, "PART 3")
        let activity = app.staticTexts["planActivityTitle"]
        XCTAssertTrue(activity.waitForExistence(timeout: 12))
        XCTAssertEqual(activity.label, "Moderately Active")
        app.buttons["planNext"].tap()

        let meals = app.staticTexts["planMealsTitle"]
        XCTAssertTrue(meals.waitForExistence(timeout: 8))
        XCTAssertEqual(meals.label, "How many meals do you have per day?")
        XCTAssertEqual(app.staticTexts["planMealCount"].label, "3 Meals / Day")
        app.buttons["planNext"].tap()

        let diet = app.staticTexts["planDietQuestion"]
        XCTAssertTrue(diet.waitForExistence(timeout: 8))
        XCTAssertEqual(diet.label, "What best describes the quality of your meals?")
        XCTAssertEqual(app.staticTexts["planDietTitle"].label, "Balanced-ish")
        app.buttons["planNext"].tap()

        XCTAssertTrue(app.staticTexts["planEarly"].waitForExistence(timeout: 8))
        app.buttons["planNext"].tap()

        let partFour = app.staticTexts["planPart"]
        XCTAssertTrue(partFour.waitForExistence(timeout: 8))
        XCTAssertEqual(partFour.label, "PART 4")
        XCTAssertEqual(app.staticTexts["planPartTitle"].label, "GET YOUR PLAN")
        let beat = app.staticTexts["planBeat"]
        XCTAssertTrue(waitLabel(beat, "500K+", timeout: 12))
        XCTAssertTrue(waitLabel(beat, "24/7", timeout: 8))
        XCTAssertTrue(waitLabel(beat, "4.5+", timeout: 8))
        let budgetText = app.staticTexts["planBudget"]
        XCTAssertTrue(budgetText.waitForExistence(timeout: 8))
        let budget = budgetText.label
        XCTAssertFalse(budget.isEmpty)
        XCTAssertFalse(app.staticTexts["planWater"].label.isEmpty)
        XCTAssertFalse(app.staticTexts["planDuration"].label.isEmpty)
        tap(app.buttons["planOpen"], in: app)

        let today = app.staticTexts["startTodayCalories"]
        XCTAssertTrue(today.waitForExistence(timeout: 12))
        XCTAssertEqual(today.label, budget)
        XCTAssertEqual(app.staticTexts["todayEaten"].label, "0")
        XCTAssertEqual(app.staticTexts["todayWater"].label, "0")
        XCTAssertFalse(app.staticTexts["startWelcome"].exists)
        XCTAssertFalse(app.staticTexts["Language"].exists)

        app.tabBars.buttons["Add"].tap()
        XCTAssertTrue(app.staticTexts["homePlacePageAdd"].waitForExistence(timeout: 8))
        tap(app.buttons["addMealLunch"], in: app)
        let query = app.textFields["addQuery"]
        XCTAssertTrue(query.waitForExistence(timeout: 8))
        query.tap()
        query.typeText("banana medium 7 8 long")
        tap(app.buttons["addSearch"], in: app)
        let food = app.buttons.matching(
            NSPredicate(format: "label == %@", mediumBananaName),
        ).firstMatch
        XCTAssertTrue(food.waitForExistence(timeout: 30))
        tap(food, in: app)
        let name = app.staticTexts["addFoodName"]
        XCTAssertTrue(name.waitForExistence(timeout: 8))
        XCTAssertEqual(name.label, mediumBananaName)
        tap(app.buttons["addLog"], in: app)
        let logged = app.staticTexts["addLoggedCalories"]
        XCTAssertTrue(logged.waitForExistence(timeout: 8))
        XCTAssertTrue(logged.label.hasSuffix(" kcal"))
        let loggedLabel = logged.label

        app.tabBars.buttons["Today"].tap()
        let lunch = app.staticTexts["todayLunch"]
        XCTAssertTrue(lunch.waitForExistence(timeout: 8))
        XCTAssertNotEqual(lunch.label, "0")
        XCTAssertEqual(loggedLabel, "\(lunch.label) kcal")
        XCTAssertEqual(app.staticTexts["todayEaten"].label, lunch.label)
        let keptLunch = lunch.label
        let shown = app.staticTexts["startTodayCalories"].label
        XCTAssertFalse(shown.isEmpty)

        tap(app.buttons["todayOpenWater"], in: app)
        let page = app.staticTexts["todayPageWater"]
        XCTAssertTrue(page.waitForExistence(timeout: 8))
        XCTAssertEqual(page.label, "0")
        tap(app.buttons["waterLog"], in: app)
        let loggedWater = expectation(for: NSPredicate(format: "label != %@", "0"), evaluatedWith: page)
        XCTAssertEqual(XCTWaiter().wait(for: [loggedWater], timeout: 8), .completed)
        let water = page.label
        tapSystemBack(app)
        let amount = app.staticTexts["todayWater"]
        XCTAssertTrue(amount.waitForExistence(timeout: 8))
        XCTAssertEqual(amount.label, water)

        app.terminate()
        let returned = XCUIApplication()
        returned.launchEnvironment["MEALIN_UI_TEST"] = "1"
        returned.launch()
        let again = returned.staticTexts["todayLunch"]
        XCTAssertTrue(again.waitForExistence(timeout: 15))
        XCTAssertEqual(again.label, keptLunch)
        XCTAssertEqual(returned.staticTexts["todayEaten"].label, keptLunch)
        XCTAssertEqual(returned.staticTexts["todayWater"].label, water)
        XCTAssertEqual(returned.staticTexts["startTodayCalories"].label, shown)
        XCTAssertFalse(returned.staticTexts["startWelcome"].exists)
        XCTAssertFalse(returned.staticTexts["Language"].exists)
    }

    private func waitLabel(_ element: XCUIElement, _ label: String, timeout: TimeInterval) -> Bool {
        let showed = expectation(for: NSPredicate(format: "label == %@", label), evaluatedWith: element)
        return XCTWaiter().wait(for: [showed], timeout: timeout) == .completed
    }

    private func tap(_ element: XCUIElement, in app: XCUIApplication) {
        reveal(element, in: app, swipeUp: true)
        element.tap()
    }

    private func tapSystemBack(_ app: XCUIApplication) {
        let back = app.navigationBars.buttons.element(boundBy: 0)
        XCTAssertTrue(back.waitForExistence(timeout: 5))
        back.tap()
    }

    private func tapFromTop(_ element: XCUIElement, in app: XCUIApplication) {
        reveal(element, in: app, swipeUp: false)
        element.tap()
    }

    private func reveal(
        _ element: XCUIElement,
        in app: XCUIApplication,
        swipeUp: Bool,
    ) {
        for _ in 0..<6 {
            if element.isHittable {
                return
            }
            if swipeUp {
                app.swipeUp()
            } else {
                app.swipeDown()
            }
        }
    }
}
