import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// The shelf names are the stored rows. This test does not calculate calories.

final class CreateFoodJourneyTest: XCTestCase {
    private let mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"

    func testCreatedFoodAndMealRemainOnTheirShelves() {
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
        let eaten = app.staticTexts["todayEaten"]
        XCTAssertTrue(eaten.waitForExistence(timeout: 10))
        XCTAssertEqual(eaten.label, "0")

        app.tabBars.firstMatch.buttons["Add"].tap()
        let title = app.staticTexts["homePlacePageAdd"]
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertEqual(title.label, "Add")
        openCreateFood(in: app)
        type("createFoodName", "Kitchen oats", in: app)
        type("createFoodCalories", "120", in: app)
        type("createFoodProtein", "4", in: app)
        type("createFoodCarbs", "20", in: app)
        type("createFoodFat", "2", in: app)
        type("createFoodServing", "1", in: app)
        tap(app.buttons["createFoodSave"], in: app)
        let food = app.staticTexts["myFoodName"]
        let foodShown = expectation(for: NSPredicate(format: "label == %@", "Kitchen oats"), evaluatedWith: food)
        XCTAssertEqual(XCTWaiter().wait(for: [foodShown], timeout: 8), .completed)
        XCTAssertEqual(app.staticTexts["addShelf"].label, "My foods")

        showShelf(app: app, button: "addTabMyMeals", title: "My meals")
        tap(app.buttons["createMealOpen"], in: app)
        let mealTitle = app.staticTexts["createMealTitle"]
        XCTAssertTrue(mealTitle.waitForExistence(timeout: 8))
        XCTAssertEqual(mealTitle.label, "Create meal")
        XCTAssertFalse(app.staticTexts["homePlacePageAdd"].exists)
        type("createMealName", "Tuesday bowl", in: app)
        type("createMealQuery", "banana medium 7 8 long", in: app)
        tap(app.buttons["createMealSearch"], in: app)
        let banana = app.buttons.matching(
            NSPredicate(format: "label == %@", mediumBananaName),
        ).firstMatch
        XCTAssertTrue(banana.waitForExistence(timeout: 30))
        tap(banana, in: app)
        let added = app.staticTexts["createMealFood"]
        let addedShown = expectation(
            for: NSPredicate(format: "label == %@", mediumBananaName),
            evaluatedWith: added,
        )
        XCTAssertEqual(XCTWaiter().wait(for: [addedShown], timeout: 8), .completed)
        tap(app.buttons["createMealSave"], in: app)
        let meal = app.staticTexts["myMealName"]
        let mealShown = expectation(for: NSPredicate(format: "label == %@", "Tuesday bowl"), evaluatedWith: meal)
        XCTAssertEqual(XCTWaiter().wait(for: [mealShown], timeout: 8), .completed)
        XCTAssertEqual(app.staticTexts["addShelf"].label, "My meals")
        showShelf(app: app, button: "addTabScanned", title: "Scanned")
        XCTAssertFalse(app.staticTexts["Tuesday bowl"].exists)

        app.terminate()
        let returned = XCUIApplication()
        returned.launchEnvironment["MEALIN_UI_TEST"] = "1"
        returned.launch()
        let eatenAgain = returned.staticTexts["todayEaten"]
        XCTAssertTrue(eatenAgain.waitForExistence(timeout: 12))
        XCTAssertEqual(eatenAgain.label, "0")
        returned.tabBars.firstMatch.buttons["Add"].tap()
        XCTAssertTrue(returned.staticTexts["homePlacePageAdd"].waitForExistence(timeout: 8))
        showShelf(app: returned, button: "addTabMyFoods", title: "My foods")
        XCTAssertEqual(returned.staticTexts["myFoodName"].label, "Kitchen oats")
        showShelf(app: returned, button: "addTabMyMeals", title: "My meals")
        XCTAssertEqual(returned.staticTexts["myMealName"].label, "Tuesday bowl")
    }

    private func openCreateFood(in app: XCUIApplication) {
        showShelf(app: app, button: "addTabMyFoods", title: "My foods")
        tap(app.buttons["createFoodOpen"], in: app)
        let title = app.staticTexts["createFoodTitle"]
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertEqual(title.label, "Create food")
        XCTAssertFalse(app.staticTexts["homePlacePageAdd"].exists)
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

    private func type(
        _ identifier: String,
        _ text: String,
        in app: XCUIApplication,
    ) {
        let field = app.textFields[identifier]
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        tap(field, in: app)
        field.typeText(text)
    }

    private func tap(_ element: XCUIElement, in app: XCUIApplication) {
        for _ in 0..<6 {
            if element.isHittable {
                element.tap()
                return
            }
            app.swipeUp()
        }
        element.tap()
    }
}
