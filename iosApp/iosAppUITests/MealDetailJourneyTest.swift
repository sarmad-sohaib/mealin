import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The calories on the detail and on Today are the stored meal.
// This test does not calculate them.

final class MealDetailJourneyTest: XCTestCase {
    private let mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"

    func testMealDetailChangesTheAmountAndKeepsTheRemoval() {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchEnvironment["MEALIN_UI_TEST"] = "1"
        app.launch()

        XCTAssertTrue(app.staticTexts["startSplash"].waitForExistence(timeout: 8))
        XCTAssertTrue(app.staticTexts["startWelcome"].waitForExistence(timeout: 15))
        let guest = app.buttons["startGuest"]
        let guestTitle = app.staticTexts["startGuestTitle"]
        guest.tap()
        if !guestTitle.waitForExistence(timeout: 5), guest.exists {
            guest.tap()
        }
        XCTAssertTrue(guestTitle.waitForExistence(timeout: 5))
        app.buttons["startLetsGo"].tap()

        let today = app.staticTexts["startTodayCalories"]
        XCTAssertTrue(today.waitForExistence(timeout: 10))
        let budget = today.label
        XCTAssertFalse(budget.isEmpty)
        XCTAssertEqual(app.staticTexts["todayEaten"].label, "0")

        app.tabBars.buttons["Add"].tap()
        XCTAssertTrue(app.staticTexts["homePlacePageAdd"].waitForExistence(timeout: 5))
        tap(app.buttons["addMealLunch"], in: app)
        let query = app.textFields["addQuery"]
        XCTAssertTrue(query.waitForExistence(timeout: 5))
        query.tap()
        query.typeText("banana medium 7 8 long")
        app.buttons["addSearch"].tap()
        let food = app.buttons.matching(
            NSPredicate(format: "label == %@", mediumBananaName),
        ).firstMatch
        XCTAssertTrue(food.waitForExistence(timeout: 30))
        tap(food, in: app)
        let name = app.staticTexts["addFoodName"]
        XCTAssertTrue(name.waitForExistence(timeout: 5))
        XCTAssertEqual(name.label, mediumBananaName)
        app.buttons["addLog"].tap()
        let logged = app.staticTexts["addLoggedCalories"]
        XCTAssertTrue(logged.waitForExistence(timeout: 8))
        XCTAssertTrue(logged.label.hasSuffix(" kcal"))
        let loggedLabel = logged.label

        app.tabBars.buttons["Today"].tap()
        let lunch = app.staticTexts["todayLunch"]
        XCTAssertTrue(lunch.waitForExistence(timeout: 8))
        XCTAssertNotEqual(lunch.label, "0")
        XCTAssertEqual(loggedLabel, "\(lunch.label) kcal")

        tap(app.buttons["todayMealLunch"], in: app)
        let detailName = app.staticTexts["mealFoodName"]
        XCTAssertTrue(detailName.waitForExistence(timeout: 8))
        XCTAssertEqual(detailName.label, mediumBananaName)
        XCTAssertEqual(app.staticTexts["mealFoodCalories"].label, loggedLabel)
        XCTAssertEqual(app.staticTexts["mealFoodQuantity"].label, "1")
        XCTAssertFalse(app.staticTexts["startTodayCalories"].exists)
        XCTAssertTrue(app.staticTexts["Lunch"].exists)

        tap(app.buttons["mealFoodMore"], in: app)
        let quantity = app.staticTexts["mealFoodQuantity"]
        let changedCalories = expectation(
            for: NSPredicate(format: "label == '2'"),
            evaluatedWith: quantity,
        )
        XCTAssertEqual(XCTWaiter().wait(for: [changedCalories], timeout: 8), .completed)
        let changed = app.staticTexts["mealFoodCalories"].label
        XCTAssertTrue(changed.hasSuffix(" kcal"))
        XCTAssertNotEqual(changed, loggedLabel)
        XCTAssertEqual(app.staticTexts["todayPageMeal"].label, String(changed.dropLast(5)))

        tapSystemBack(app)
        let updatedLunch = app.staticTexts["todayLunch"]
        XCTAssertTrue(updatedLunch.waitForExistence(timeout: 8))
        XCTAssertEqual(updatedLunch.label, String(changed.dropLast(5)))
        XCTAssertEqual(app.staticTexts["todayEaten"].label, updatedLunch.label)
        XCTAssertEqual(app.staticTexts["todayBreakfast"].label, "0")
        XCTAssertEqual(app.staticTexts["todayDinner"].label, "0")
        XCTAssertEqual(app.staticTexts["todaySnacks"].label, "0")
        let remaining = app.staticTexts["startTodayCalories"].label
        XCTAssertNotEqual(remaining, budget)
        XCTAssertFalse(app.staticTexts["mealFoodName"].exists)

        app.terminate()
        let returned = XCUIApplication()
        returned.launchEnvironment["MEALIN_UI_TEST"] = "1"
        returned.launch()
        let again = returned.staticTexts["todayLunch"]
        XCTAssertTrue(again.waitForExistence(timeout: 12))
        XCTAssertEqual(again.label, String(changed.dropLast(5)))
        XCTAssertEqual(returned.staticTexts["startTodayCalories"].label, remaining)

        tap(returned.buttons["todayMealLunch"], in: returned)
        XCTAssertTrue(returned.staticTexts["mealFoodName"].waitForExistence(timeout: 8))
        XCTAssertEqual(returned.staticTexts["mealFoodQuantity"].label, "2")
        XCTAssertEqual(returned.staticTexts["mealFoodCalories"].label, changed)
        tap(returned.buttons["mealFoodRemove"], in: returned)
        let cleared = expectation(
            for: NSPredicate(format: "label == '0'"),
            evaluatedWith: returned.staticTexts["todayPageMeal"],
        )
        XCTAssertEqual(XCTWaiter().wait(for: [cleared], timeout: 8), .completed)
        XCTAssertFalse(returned.staticTexts["mealFoodName"].exists)
        tapSystemBack(returned)
        XCTAssertTrue(returned.staticTexts["todayLunch"].waitForExistence(timeout: 8))
        XCTAssertEqual(returned.staticTexts["todayLunch"].label, "0")
        XCTAssertEqual(returned.staticTexts["todayEaten"].label, "0")
        XCTAssertEqual(returned.staticTexts["startTodayCalories"].label, budget)

        returned.terminate()
        let empty = XCUIApplication()
        empty.launchEnvironment["MEALIN_UI_TEST"] = "1"
        empty.launch()
        XCTAssertTrue(empty.staticTexts["todayLunch"].waitForExistence(timeout: 12))
        XCTAssertEqual(empty.staticTexts["todayLunch"].label, "0")
        XCTAssertEqual(empty.staticTexts["todayEaten"].label, "0")
        XCTAssertEqual(empty.staticTexts["startTodayCalories"].label, budget)
        XCTAssertEqual(empty.staticTexts["todayBreakfast"].label, "0")
    }

    private func tapSystemBack(_ app: XCUIApplication) {
        let back = app.navigationBars.buttons.element(boundBy: 0)
        XCTAssertTrue(back.waitForExistence(timeout: 5))
        back.tap()
    }

    private func tap(_ element: XCUIElement, in app: XCUIApplication) {
        for _ in 0..<4 {
            if element.isHittable {
                element.tap()
                return
            }
            app.swipeUp()
        }
        element.tap()
    }
}
