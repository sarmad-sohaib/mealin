import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The amount on screen is the stored water log. This test does not add container sizes.

final class WaterJourneyTest: XCTestCase {
    private let containers: [(Int, String)] = [
        (1, "Water Dispenser Cup"),
        (2, "Small Glass"),
        (3, "Tall Glass"),
        (4, "Large Mug"),
        (5, "Standard Water Bottle"),
        (6, "Juice Bottle"),
        (7, "Sports Bottle"),
        (8, "Large Water Bottle"),
        (9, "Travel Bottle"),
    ]

    func testLoggedWaterAndTheEditedContainerRemain() {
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
        XCTAssertEqual(app.staticTexts["todayWater"].label, "0")

        tap(app.buttons["todayOpenWater"], in: app)
        let page = app.staticTexts["todayPageWater"]
        XCTAssertTrue(page.waitForExistence(timeout: 8))
        XCTAssertEqual(page.label, "0")
        XCTAssertEqual(app.staticTexts["waterConsumed"].label, "0 ml")
        XCTAssertFalse(app.staticTexts["startTodayCalories"].exists)
        XCTAssertTrue(app.staticTexts["Water"].exists)
        for pair in containers {
            let button = app.buttons["waterContainer.\(pair.0)"]
            XCTAssertTrue(button.waitForExistence(timeout: 5))
            XCTAssertTrue(button.label.contains(pair.1))
            let size = app.staticTexts["waterContainerMl.\(pair.0)"]
            XCTAssertTrue(size.waitForExistence(timeout: 2))
        }
        XCTAssertEqual(app.staticTexts["waterContainerMl.2"].label, "250")
        XCTAssertEqual(app.staticTexts["waterContainerMl.9"].label, "800")

        tap(app.buttons["waterLog"], in: app)
        let consumed = app.staticTexts["waterConsumed"]
        let logged = expectation(for: NSPredicate(format: "label == %@", "250 ml"), evaluatedWith: consumed)
        XCTAssertEqual(XCTWaiter().wait(for: [logged], timeout: 8), .completed)
        XCTAssertEqual(app.staticTexts["todayPageWater"].label, "250")

        tap(app.buttons["waterSettings"], in: app)
        let edit = app.buttons["waterEdit.9"]
        XCTAssertTrue(edit.waitForExistence(timeout: 8))
        XCTAssertFalse(app.staticTexts["todayPageWater"].exists)
        tap(edit, in: app)
        let field = app.textFields["waterContainerSize"]
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        field.tap()
        field.typeText("810")
        tap(app.buttons["waterSaveContainer"], in: app)
        let edited = app.staticTexts["waterContainerMl.9"]
        let savedSize = expectation(for: NSPredicate(format: "label == %@", "810"), evaluatedWith: edited)
        XCTAssertEqual(XCTWaiter().wait(for: [savedSize], timeout: 8), .completed)
        XCTAssertEqual(app.staticTexts["waterConsumed"].label, "250 ml")
        XCTAssertEqual(app.staticTexts["todayPageWater"].label, "250")
        XCTAssertTrue(app.buttons["waterContainer.9"].label.contains("Travel Bottle"))
        XCTAssertEqual(app.staticTexts["waterContainerMl.2"].label, "250")

        tapSystemBack(app)
        let amount = app.staticTexts["todayWater"]
        XCTAssertTrue(amount.waitForExistence(timeout: 8))
        XCTAssertEqual(amount.label, "250")
        XCTAssertFalse(app.staticTexts["waterConsumed"].exists)
        XCTAssertTrue(app.staticTexts["startTodayCalories"].exists)

        app.terminate()
        let returned = XCUIApplication()
        returned.launchEnvironment["MEALIN_UI_TEST"] = "1"
        returned.launch()
        let again = returned.staticTexts["todayWater"]
        XCTAssertTrue(again.waitForExistence(timeout: 12))
        XCTAssertEqual(again.label, "250")
        tap(returned.buttons["todayOpenWater"], in: returned)
        XCTAssertTrue(returned.staticTexts["waterConsumed"].waitForExistence(timeout: 8))
        XCTAssertEqual(returned.staticTexts["waterConsumed"].label, "250 ml")
        XCTAssertEqual(returned.staticTexts["waterContainerMl.9"].label, "810")
        XCTAssertEqual(returned.staticTexts["todayPageWater"].label, "250")
        XCTAssertTrue(returned.buttons["waterContainer.9"].label.contains("Travel Bottle"))
        XCTAssertEqual(returned.staticTexts["waterContainerMl.1"].label, "200")
    }

    private func tapSystemBack(_ app: XCUIApplication) {
        let back = app.navigationBars.buttons.element(boundBy: 0)
        XCTAssertTrue(back.waitForExistence(timeout: 5))
        back.tap()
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
