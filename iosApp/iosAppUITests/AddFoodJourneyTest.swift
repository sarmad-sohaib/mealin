import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The calories on the detail and on Today are the stored meal.
// This test does not calculate them.

final class AddFoodJourneyTest: XCTestCase {
    private let mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"

    func testAddLogsACatalogFoodAndTodayKeepsIt() {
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

        tap(app.buttons["todayOpenAdd"], in: app)
        let title = app.staticTexts["homePlacePageAdd"]
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        XCTAssertEqual(title.label, "Add")
        XCTAssertFalse(app.staticTexts["startTodayCalories"].isHittable)
        showShelf(app: app, button: "addTabAll", title: "All")
        showShelf(app: app, button: "addTabMyFoods", title: "My foods")
        showShelf(app: app, button: "addTabMyMeals", title: "My meals")
        showShelf(app: app, button: "addTabScanned", title: "Scanned")
        showShelf(app: app, button: "addTabDescribed", title: "Described")
        app.tabBars.buttons["Today"].tap()
        XCTAssertTrue(app.staticTexts["startTodayCalories"].waitForExistence(timeout: 5))
        XCTAssertEqual(app.staticTexts["startTodayCalories"].label, budget)
        XCTAssertEqual(app.staticTexts["todayEaten"].label, "0")

        app.tabBars.buttons["Add"].tap()
        XCTAssertTrue(app.staticTexts["homePlacePageAdd"].waitForExistence(timeout: 5))
        XCTAssertEqual(app.staticTexts["homePlacePageAdd"].label, "Add")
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
        XCTAssertEqual(app.staticTexts["todayEaten"].label, lunch.label)
        XCTAssertEqual(app.staticTexts["todayBreakfast"].label, "0")
        XCTAssertEqual(app.staticTexts["todayDinner"].label, "0")
        XCTAssertEqual(app.staticTexts["todaySnacks"].label, "0")
        let remaining = app.staticTexts["startTodayCalories"].label
        XCTAssertNotEqual(remaining, budget)
        let keptLunch = lunch.label

        app.terminate()
        let returned = XCUIApplication()
        returned.launchEnvironment["MEALIN_UI_TEST"] = "1"
        returned.launch()
        let again = returned.staticTexts["todayLunch"]
        XCTAssertTrue(again.waitForExistence(timeout: 12))
        XCTAssertEqual(again.label, keptLunch)
        XCTAssertEqual(returned.staticTexts["todayEaten"].label, keptLunch)
        XCTAssertEqual(returned.staticTexts["todayBreakfast"].label, "0")
        XCTAssertEqual(returned.staticTexts["startTodayCalories"].label, remaining)
    }

    private func showShelf(
        app: XCUIApplication,
        button: String,
        title: String,
    ) {
        tap(app.buttons[button], in: app)
        let shelf = app.staticTexts["addShelf"]
        XCTAssertTrue(shelf.waitForExistence(timeout: 5))
        XCTAssertEqual(shelf.label, title)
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
