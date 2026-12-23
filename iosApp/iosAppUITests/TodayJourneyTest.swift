import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The numbers on Today are the stored day. This test does not subtract them.
// Health Connect and the premium card are not on the screen.

final class TodayJourneyTest: XCTestCase {
    func testTodayShowsTheStoredDayAndOpensEachPlace() {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchEnvironment["MEALIN_UI_TEST"] = "1"
        app.launch()

        XCTAssertTrue(app.staticTexts["startSplash"].waitForExistence(timeout: 8))
        XCTAssertTrue(app.staticTexts["startWelcome"].waitForExistence(timeout: 15))
        app.buttons["startGuest"].tap()
        let calories = app.staticTexts["startCalories"]
        XCTAssertTrue(calories.waitForExistence(timeout: 5))
        app.buttons["startHigh"].tap()
        let high = expectation(for: NSPredicate(format: "label == %@", "2400"), evaluatedWith: calories)
        XCTAssertEqual(XCTWaiter().wait(for: [high], timeout: 5), .completed)
        app.buttons["startMinus"].tap()
        let changed = expectation(for: NSPredicate(format: "label != %@", "2400"), evaluatedWith: calories)
        XCTAssertEqual(XCTWaiter().wait(for: [changed], timeout: 5), .completed)
        let chosen = calories.label
        XCTAssertFalse(chosen.isEmpty)
        app.buttons["startLetsGo"].tap()

        let today = app.staticTexts["startTodayCalories"]
        XCTAssertTrue(today.waitForExistence(timeout: 10))
        XCTAssertEqual(today.label, chosen)
        XCTAssertTrue(app.otherElements["todayDayStrip"].waitForExistence(timeout: 5))
        XCTAssertLessThan(app.otherElements["todayDayStrip"].frame.minY, app.staticTexts["todayEaten"].frame.minY)
        XCTAssertLessThan(app.staticTexts["todayEaten"].frame.midX, app.staticTexts["todayBurned"].frame.midX)
        XCTAssertLessThan(app.staticTexts["todayBurned"].frame.midX, today.frame.midX)
        XCTAssertLessThan(app.staticTexts["todayEaten"].frame.minY, app.buttons["todayMealBreakfast"].frame.minY)
        XCTAssertLessThan(app.buttons["todayMealBreakfast"].frame.minY, app.buttons["todayMealLunch"].frame.minY)
        XCTAssertLessThan(app.buttons["todayMealLunch"].frame.minY, app.buttons["todayMealDinner"].frame.minY)
        XCTAssertLessThan(app.buttons["todayMealDinner"].frame.minY, app.buttons["todayMealSnacks"].frame.minY)
        XCTAssertLessThan(app.buttons["todayMealSnacks"].frame.minY, app.buttons["todayOpenWater"].frame.minY)
        XCTAssertLessThan(app.buttons["todayOpenWater"].frame.minY, app.otherElements["todayWeightChart"].frame.minY)
        XCTAssertLessThan(app.otherElements["todayWeightChart"].frame.minY, app.staticTexts["todayCurrentWeight"].frame.minY)
        XCTAssertLessThan(app.staticTexts["todayCurrentWeight"].frame.midX, app.buttons["todayWeighIn"].frame.midX)

        XCTAssertEqual(app.staticTexts["todayEaten"].label, "0")
        XCTAssertEqual(app.staticTexts["todayBurned"].label, "0")
        XCTAssertEqual(app.staticTexts["todayBreakfast"].label, "0")
        XCTAssertEqual(app.staticTexts["todayLunch"].label, "0")
        XCTAssertEqual(app.staticTexts["todayDinner"].label, "0")
        XCTAssertEqual(app.staticTexts["todaySnacks"].label, "0")
        XCTAssertEqual(app.staticTexts["todayWater"].label, "0")
        let weight = app.staticTexts["todayCurrentWeight"]
        XCTAssertTrue(weight.waitForExistence(timeout: 5))
        XCTAssertFalse(weight.label.isEmpty)
        let current = weight.label
        XCTAssertFalse(app.staticTexts["Health Connect"].exists)
        XCTAssertFalse(app.staticTexts["Premium"].exists)
        XCTAssertFalse(app.buttons["Health Connect"].exists)
        XCTAssertFalse(app.buttons["Premium"].exists)

        let selected = app.buttons["todayDaySelected"]
        XCTAssertTrue(selected.waitForExistence(timeout: 5))
        let day = selected.label
        XCTAssertFalse(day.isEmpty)
        XCTAssertTrue(app.buttons["todayDay"].firstMatch.waitForExistence(timeout: 5))
        app.buttons["todayDay"].firstMatch.tap()
        let moved = expectation(for: NSPredicate(format: "label != %@", day), evaluatedWith: selected)
        XCTAssertEqual(XCTWaiter().wait(for: [moved], timeout: 5), .completed)
        XCTAssertEqual(app.staticTexts["startTodayCalories"].label, chosen)
        XCTAssertEqual(app.staticTexts["todayEaten"].label, "0")

        openAndReturn(
            app: app,
            button: "todaySettings",
            page: "todayPageSettings",
            pageText: "Settings",
            calories: chosen,
        )
        openAndReturn(
            app: app,
            button: "todayMealBreakfast",
            page: "todayPageMeal",
            pageText: "0",
            calories: chosen,
            caption: "Breakfast",
        )
        openAndReturn(
            app: app,
            button: "todayOpenWater",
            page: "todayPageWater",
            pageText: "0",
            calories: chosen,
            caption: "Water",
        )
        tap(app.buttons["todayWeighIn"], in: app)
        let weighIn = app.staticTexts["todayPageWeighIn"]
        XCTAssertTrue(weighIn.waitForExistence(timeout: 5))
        XCTAssertEqual(weighIn.label, "Weigh-in")
        XCTAssertEqual(app.staticTexts["todayPageWeight"].label, current)
        XCTAssertFalse(app.staticTexts["startTodayCalories"].exists)
        tapSystemBack(app)
        XCTAssertTrue(app.staticTexts["startTodayCalories"].waitForExistence(timeout: 5))
        XCTAssertEqual(app.staticTexts["startTodayCalories"].label, chosen)
        XCTAssertFalse(app.staticTexts["todayPageWeighIn"].exists)
        XCTAssertEqual(app.staticTexts["todayCurrentWeight"].label, current)

        app.tabBars.buttons["Add"].tap()
        let add = app.staticTexts["homePlacePageAdd"]
        XCTAssertTrue(add.waitForExistence(timeout: 5))
        XCTAssertEqual(add.label, "Add")
        XCTAssertFalse(app.staticTexts["startTodayCalories"].isHittable)
        app.tabBars.buttons["Today"].tap()
        XCTAssertTrue(app.staticTexts["startTodayCalories"].waitForExistence(timeout: 5))
        XCTAssertEqual(app.staticTexts["startTodayCalories"].label, chosen)
        XCTAssertTrue(app.staticTexts["startTodayCalories"].isHittable)
        XCTAssertEqual(app.staticTexts["todayEaten"].label, "0")
        XCTAssertEqual(app.staticTexts["todayBurned"].label, "0")
        XCTAssertEqual(app.staticTexts["todayWater"].label, "0")
        XCTAssertFalse(app.staticTexts["Health Connect"].exists)
        XCTAssertFalse(app.staticTexts["Premium"].exists)
    }

    private func openAndReturn(
        app: XCUIApplication,
        button: String,
        page: String,
        pageText: String,
        calories: String,
        caption: String? = nil,
    ) {
        tap(app.buttons[button], in: app)
        let pageLabel = app.staticTexts[page]
        XCTAssertTrue(pageLabel.waitForExistence(timeout: 5))
        XCTAssertEqual(pageLabel.label, pageText)
        XCTAssertFalse(app.staticTexts["startTodayCalories"].exists)
        if let caption {
            XCTAssertTrue(app.staticTexts[caption].exists)
        }
        tapSystemBack(app)
        let today = app.staticTexts["startTodayCalories"]
        XCTAssertTrue(today.waitForExistence(timeout: 5))
        XCTAssertEqual(today.label, calories)
        XCTAssertFalse(app.staticTexts[page].exists)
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
