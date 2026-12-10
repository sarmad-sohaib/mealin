import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Activities: docs/decisions/2026-12-10-activities-show-the-stored-burn.md
// The burn on screen is the stored day total. This test does not multiply a MET.

final class ActivityJourneyTest: XCTestCase {
    func testLoggedActivityAndTheBurnRemain() {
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
        let burned = app.staticTexts["todayBurned"]
        XCTAssertTrue(burned.waitForExistence(timeout: 10))
        XCTAssertEqual(burned.label, "0")

        app.tabBars.firstMatch.buttons["Activities"].tap()
        let title = app.staticTexts["homePlacePageActivities"]
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertEqual(title.label, "Activities")
        XCTAssertEqual(app.staticTexts["activityBurn"].label, "0")
        XCTAssertFalse(app.staticTexts["activityLoggedName"].exists)
        XCTAssertFalse(app.staticTexts["startTodayCalories"].isHittable)

        tap(app.buttons["activityOpenList"], in: app)
        let choice = app.buttons["activityChoice138"]
        XCTAssertTrue(choice.waitForExistence(timeout: 8))
        XCTAssertFalse(app.staticTexts["homePlacePageActivities"].exists)
        choice.tap()
        let level = app.buttons["activityLevelLow"]
        XCTAssertTrue(level.waitForExistence(timeout: 8))
        level.tap()
        let duration = app.textFields["activityDuration"]
        XCTAssertTrue(duration.waitForExistence(timeout: 5))
        duration.tap()
        duration.typeText("30")
        tap(app.buttons["activityLog"], in: app)

        let loggedBurn = app.staticTexts["activityBurn"]
        let saved = expectation(for: NSPredicate(format: "label != %@", "0"), evaluatedWith: loggedBurn)
        XCTAssertEqual(XCTWaiter().wait(for: [saved], timeout: 8), .completed)
        XCTAssertEqual(app.staticTexts["homePlacePageActivities"].label, "Activities")
        XCTAssertEqual(app.staticTexts["activityLoggedName"].label, "Animal Care")
        let burn = loggedBurn.label
        XCTAssertFalse(burn.isEmpty)

        app.tabBars.firstMatch.buttons["Today"].tap()
        let todayBurn = app.staticTexts["todayBurned"]
        let shown = expectation(for: NSPredicate(format: "label == %@", burn), evaluatedWith: todayBurn)
        XCTAssertEqual(XCTWaiter().wait(for: [shown], timeout: 8), .completed)
        XCTAssertFalse(app.staticTexts["homePlacePageActivities"].exists)

        app.terminate()
        let returned = XCUIApplication()
        returned.launchEnvironment["MEALIN_UI_TEST"] = "1"
        returned.launch()
        let again = returned.staticTexts["todayBurned"]
        XCTAssertTrue(again.waitForExistence(timeout: 12))
        XCTAssertEqual(again.label, burn)
        returned.tabBars.firstMatch.buttons["Activities"].tap()
        let activityAgain = returned.staticTexts["activityBurn"]
        XCTAssertTrue(activityAgain.waitForExistence(timeout: 8))
        XCTAssertEqual(activityAgain.label, burn)
        XCTAssertEqual(returned.staticTexts["activityLoggedName"].label, "Animal Care")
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
