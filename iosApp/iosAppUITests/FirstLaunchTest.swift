import XCTest

// The calorie target on Today is the number already on the guest screen.
// This test does not add or clamp that number.
// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md

final class FirstLaunchTest: XCTestCase {
    func testSplashThenIntroAndStartNowOpensPartOne() {
        let app = launchFresh()
        XCTAssertTrue(app.staticTexts["startSplash"].waitForExistence(timeout: 5))
        let welcome = app.staticTexts["startWelcome"]
        XCTAssertTrue(welcome.waitForExistence(timeout: 10))
        XCTAssertEqual(welcome.label, "Welcome!")
        XCTAssertEqual(app.buttons["startStartNow"].label, "START NOW")
        XCTAssertEqual(app.buttons["startGuest"].label, "Continue as a Guest")
        XCTAssertFalse(app.staticTexts["Language"].exists)
        XCTAssertTrue(app.staticTexts["startPersonalized"].exists)

        app.buttons["startStartNow"].tap()
        let part = app.staticTexts["startPart"]
        XCTAssertTrue(part.waitForExistence(timeout: 5))
        XCTAssertEqual(part.label, "PART 1")
        XCTAssertEqual(app.staticTexts["startPartTitle"].label, "KNOW YOUR BODY")
        XCTAssertFalse(app.staticTexts["Set up your profile details"].exists)
        XCTAssertFalse(app.staticTexts["Language"].exists)
    }

    func testGuestTargetOpensTodayAndASavedProfileReturnsThere() {
        let app = launchFresh()
        XCTAssertTrue(app.staticTexts["startSplash"].waitForExistence(timeout: 5))
        XCTAssertTrue(app.staticTexts["startWelcome"].waitForExistence(timeout: 10))
        XCTAssertFalse(app.staticTexts["Language"].exists)
        app.buttons["startGuest"].tap()

        let calories = app.staticTexts["startCalories"]
        XCTAssertTrue(calories.waitForExistence(timeout: 5))
        XCTAssertEqual(calories.label, "1800")
        XCTAssertTrue(app.staticTexts["startBand"].label.contains("losing weight"))

        app.buttons["startHigh"].tap()
        let high = expectation(for: NSPredicate(format: "label == %@", "2400"), evaluatedWith: calories)
        XCTAssertEqual(XCTWaiter().wait(for: [high], timeout: 5), .completed)
        XCTAssertTrue(app.staticTexts["startBand"].label.contains("gaining weight"))

        app.buttons["startMinus"].tap()
        let changed = expectation(for: NSPredicate(format: "label != %@", "2400"), evaluatedWith: calories)
        XCTAssertEqual(XCTWaiter().wait(for: [changed], timeout: 5), .completed)
        let chosen = calories.label
        XCTAssertTrue(app.staticTexts["startBand"].label.contains("maintaining weight"))

        app.buttons["startLetsGo"].tap()
        let today = app.staticTexts["startTodayCalories"]
        XCTAssertTrue(today.waitForExistence(timeout: 10))
        XCTAssertEqual(today.label, chosen)
        XCTAssertEqual(app.staticTexts["startToday"].label, "Today")

        app.terminate()
        let returned = XCUIApplication()
        returned.launch()
        let again = returned.staticTexts["startTodayCalories"]
        XCTAssertTrue(again.waitForExistence(timeout: 10))
        XCTAssertEqual(again.label, chosen)
        XCTAssertFalse(returned.staticTexts["startWelcome"].exists)
        XCTAssertFalse(returned.buttons["startStartNow"].exists)
        XCTAssertFalse(returned.staticTexts["Language"].exists)
    }

    private func launchFresh() -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchEnvironment["MEALIN_UI_TEST"] = "1"
        app.launch()
        return app
    }
}
