import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Progress: docs/decisions/2026-12-10-progress-returns-from-the-goal-steps.md
// The weight and the goal on screen are the stored rows. This test does not convert them.

final class ProgressJourneyTest: XCTestCase {
    func testLoggedWeightAndTheGoalRemain() {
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
        XCTAssertTrue(app.staticTexts["startTodayCalories"].waitForExistence(timeout: 10))

        app.tabBars.firstMatch.buttons["Progress"].tap()
        let title = app.staticTexts["homePlacePageProgress"]
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertEqual(title.label, "Progress")
        XCTAssertEqual(app.staticTexts["progressWeight"].label, "0")
        XCTAssertFalse(app.staticTexts["progressGoal"].exists)
        XCTAssertFalse(app.staticTexts["startTodayCalories"].isHittable)

        let field = app.textFields["progressWeightField"]
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        field.tap()
        field.typeText("180")
        tap(app.buttons["progressLog"], in: app)
        let logged = app.staticTexts["progressWeight"]
        let loggedWeight = expectation(for: NSPredicate(format: "label == %@", "180"), evaluatedWith: logged)
        XCTAssertEqual(XCTWaiter().wait(for: [loggedWeight], timeout: 8), .completed)

        tap(app.buttons["progressSettings"], in: app)
        let settingsWeight = app.staticTexts["progressSettingsWeight"]
        XCTAssertTrue(settingsWeight.waitForExistence(timeout: 8))
        XCTAssertEqual(settingsWeight.label, "180")
        XCTAssertFalse(app.staticTexts["homePlacePageProgress"].exists)
        tap(app.buttons["progressChangeGoal"], in: app)
        let lose = app.buttons["goalLose"]
        XCTAssertTrue(lose.waitForExistence(timeout: 8))
        lose.tap()
        let next = app.buttons["goalNext"]
        XCTAssertTrue(next.waitForExistence(timeout: 8))
        next.tap()
        let targetValue = app.staticTexts["goalTargetValue"]
        XCTAssertTrue(targetValue.waitForExistence(timeout: 8))
        let target = targetValue.label
        XCTAssertFalse(target.isEmpty)
        app.buttons["goalNext"].tap()
        XCTAssertTrue(app.staticTexts["goalPaceValue"].waitForExistence(timeout: 8))
        app.buttons["goalNext"].tap()
        XCTAssertTrue(app.staticTexts["goalBudget"].waitForExistence(timeout: 8))
        app.buttons["goalNext"].tap()

        let goal = app.staticTexts["progressGoal"]
        let savedGoal = expectation(for: NSPredicate(format: "label == %@", "LooseWeight"), evaluatedWith: goal)
        XCTAssertEqual(XCTWaiter().wait(for: [savedGoal], timeout: 8), .completed)
        XCTAssertEqual(app.staticTexts["homePlacePageProgress"].label, "Progress")
        XCTAssertEqual(app.staticTexts["progressWeight"].label, "180")
        XCTAssertEqual(app.staticTexts["progressTarget"].label, target)

        tap(app.buttons["progressSettings"], in: app)
        tap(app.buttons["progressPersonal"], in: app)
        XCTAssertTrue(app.staticTexts["progressGender"].waitForExistence(timeout: 8))
        XCTAssertEqual(app.staticTexts["progressGender"].label, "MALE")
        XCTAssertEqual(app.staticTexts["progressAge"].label, "0")
        XCTAssertEqual(app.staticTexts["progressHeight"].label, "0")
        XCTAssertFalse(app.staticTexts["progressGoal"].exists)

        app.terminate()
        let returned = XCUIApplication()
        returned.launchEnvironment["MEALIN_UI_TEST"] = "1"
        returned.launch()
        XCTAssertTrue(returned.staticTexts["startTodayCalories"].waitForExistence(timeout: 12))
        returned.tabBars.firstMatch.buttons["Progress"].tap()
        let again = returned.staticTexts["progressWeight"]
        XCTAssertTrue(again.waitForExistence(timeout: 8))
        XCTAssertEqual(again.label, "180")
        XCTAssertEqual(returned.staticTexts["progressGoal"].label, "LooseWeight")
        XCTAssertEqual(returned.staticTexts["progressTarget"].label, target)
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
