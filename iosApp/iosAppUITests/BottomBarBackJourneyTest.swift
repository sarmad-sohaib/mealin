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

        tapSystemBack(app)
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
        tapSystemBack(app)
        XCTAssertTrue(app.staticTexts["startTodayCalories"].waitForExistence(timeout: 8))
        XCTAssertEqual(app.staticTexts["startTodayCalories"].label, chosen)
    }

    func testTodayRetapFromWaterSettingsShowsTheLoggedAmount() {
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
        tap(app.buttons["waterLog"], in: app)
        let loggedWater = expectation(for: NSPredicate(format: "label != %@", "0"), evaluatedWith: page)
        XCTAssertEqual(XCTWaiter().wait(for: [loggedWater], timeout: 8), .completed)
        let water = page.label
        XCTAssertFalse(water.isEmpty)

        tap(app.buttons["waterSettings"], in: app)
        XCTAssertTrue(app.buttons["waterEdit.9"].waitForExistence(timeout: 8))
        XCTAssertFalse(app.staticTexts["todayPageWater"].exists)

        app.tabBars.firstMatch.buttons["Today"].tap()
        let amount = app.staticTexts["todayWater"]
        XCTAssertTrue(amount.waitForExistence(timeout: 8))
        let shown = expectation(for: NSPredicate(format: "label == %@", water), evaluatedWith: amount)
        XCTAssertEqual(XCTWaiter().wait(for: [shown], timeout: 8), .completed)
        XCTAssertTrue(app.staticTexts["startTodayCalories"].exists)
        XCTAssertFalse(app.buttons["waterEdit.9"].exists)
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
