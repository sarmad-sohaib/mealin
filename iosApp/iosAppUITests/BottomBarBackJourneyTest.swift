import XCTest

// Back: docs/decisions/2026-12-22-bottom-bar-back-and-tab-stacks.md
// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The calorie number on Today is the one already on screen.
// This test does not add or clamp that number.

final class BottomBarBackJourneyTest: XCTestCase {
    func testTabsKeepTheirInnerScreenAndUseTheSystemBackButton() {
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
        let calories = app.staticTexts["startTodayCalories"]
        XCTAssertTrue(calories.waitForExistence(timeout: 10))
        let chosen = calories.label
        XCTAssertFalse(chosen.isEmpty)

        app.tabBars.firstMatch.buttons["Activities"].tap()
        XCTAssertTrue(app.staticTexts["homePlacePageActivities"].waitForExistence(timeout: 8))
        tap(app.buttons["activityOpenList"], in: app)
        XCTAssertTrue(app.buttons["activityChoice138"].waitForExistence(timeout: 8))
        XCTAssertFalse(app.buttons["activityBack"].exists)
        XCTAssertTrue(app.navigationBars.buttons.firstMatch.waitForExistence(timeout: 5))

        swipeBack(app)
        XCTAssertTrue(app.staticTexts["homePlacePageActivities"].waitForExistence(timeout: 8))
        XCTAssertTrue(app.tabBars.firstMatch.buttons["Activities"].isSelected)
        XCTAssertFalse(app.staticTexts["startTodayCalories"].isHittable)

        tap(app.buttons["activityOpenList"], in: app)
        XCTAssertTrue(app.buttons["activityChoice138"].waitForExistence(timeout: 8))
        app.tabBars.firstMatch.buttons["Today"].tap()
        XCTAssertTrue(app.staticTexts["startTodayCalories"].waitForExistence(timeout: 8))
        XCTAssertEqual(app.staticTexts["startTodayCalories"].label, chosen)
        app.tabBars.firstMatch.buttons["Activities"].tap()
        XCTAssertTrue(app.buttons["activityChoice138"].waitForExistence(timeout: 8))

        app.tabBars.firstMatch.buttons["Activities"].tap()
        XCTAssertTrue(app.staticTexts["homePlacePageActivities"].waitForExistence(timeout: 8))
        XCTAssertFalse(app.buttons["activityChoice138"].exists)

        app.tabBars.firstMatch.buttons["Today"].tap()
        XCTAssertTrue(app.staticTexts["startTodayCalories"].waitForExistence(timeout: 8))
        tap(app.buttons["todaySettings"], in: app)
        XCTAssertTrue(app.staticTexts["todayPageSettings"].waitForExistence(timeout: 8))
        XCTAssertFalse(app.buttons["todayBack"].exists)
        app.navigationBars.buttons.firstMatch.tap()
        XCTAssertTrue(app.staticTexts["startTodayCalories"].waitForExistence(timeout: 8))
        XCTAssertEqual(app.staticTexts["startTodayCalories"].label, chosen)
    }

    private func swipeBack(_ app: XCUIApplication) {
        let start = app.coordinate(withNormalizedOffset: CGVector(dx: 0.02, dy: 0.5))
        let end = app.coordinate(withNormalizedOffset: CGVector(dx: 0.6, dy: 0.5))
        start.press(forDuration: 0.05, thenDragTo: end)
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
