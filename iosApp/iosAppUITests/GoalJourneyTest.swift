import XCTest

// Goal: docs/decisions/2026-12-07-goal-pages-stay-on-the-onboarding-store.md
// The numbers on screen are already on the goal state.
// This test does not convert pounds, compute a BMI, or call calorieBudget.

final class GoalJourneyTest: XCTestCase {
    func testLoseWeightReachesPartThreeAndBackMovesOnePage() {
        let app = openMainGoal()
        XCTAssertFalse(app.buttons["goalNext"].exists)
        XCTAssertEqual(
            app.staticTexts["goalLoseInsight"].label,
            "At 26, your BMI is 25.5 (overweight). Great choice! Losing weight can improve your energy and reduce health risks.",
        )
        XCTAssertTrue(app.staticTexts["Get in Shape"].exists)
        app.buttons["goalLose"].tap()
        XCTAssertTrue(app.buttons["goalNext"].waitForExistence(timeout: 5))
        app.buttons["goalNext"].tap()

        let targetTitle = app.staticTexts["goalTargetTitle"]
        XCTAssertTrue(targetTitle.waitForExistence(timeout: 5))
        XCTAssertEqual(targetTitle.label, "What is your target weight?")
        waitLabel(app.staticTexts["goalTargetValue"], "146")
        XCTAssertEqual(app.staticTexts["goalCurrentWeight"].label, "172")
        XCTAssertTrue(app.sliders["goalRuler"].exists)
        app.buttons["goalTargetPlus"].tap()
        waitLabel(app.staticTexts["goalTargetValue"], "147")
        app.buttons["goalUnitKg"].tap()
        waitLabel(app.staticTexts["goalTargetValue"], "67")
        app.buttons["goalUnitLb"].tap()
        waitLabel(app.staticTexts["goalTargetValue"], "147")
        app.buttons["goalNext"].tap()

        let pace = app.staticTexts["goalPaceTitle"]
        XCTAssertTrue(pace.waitForExistence(timeout: 5))
        XCTAssertEqual(pace.label, "How fast you want to reach your goal?")
        XCTAssertTrue(app.staticTexts["goalTurtle"].exists)
        XCTAssertTrue(app.staticTexts["goalRabbit"].exists)
        XCTAssertTrue(app.staticTexts["goalPaceValue"].exists)
        app.buttons["goalBack"].tap()
        XCTAssertTrue(app.staticTexts["goalTargetTitle"].waitForExistence(timeout: 5))
        XCTAssertFalse(app.staticTexts["goalPaceTitle"].exists)
        app.buttons["goalBack"].tap()
        XCTAssertTrue(app.staticTexts["goalTitle"].waitForExistence(timeout: 5))
        app.buttons["goalGain"].tap()
        XCTAssertTrue(app.buttons["goalNext"].waitForExistence(timeout: 5))
        app.buttons["goalNext"].tap()
        waitLabel(app.staticTexts["goalTargetValue"], "179")
        app.buttons["goalBack"].tap()
        app.buttons["goalLose"].tap()
        XCTAssertTrue(app.buttons["goalNext"].waitForExistence(timeout: 5))
        app.buttons["goalNext"].tap()
        waitLabel(app.staticTexts["goalTargetValue"], "146")
        app.buttons["goalNext"].tap()
        XCTAssertTrue(app.staticTexts["goalPaceTitle"].waitForExistence(timeout: 5))
        app.buttons["goalNext"].tap()

        let achievable = app.staticTexts["goalAchievable"]
        XCTAssertTrue(achievable.waitForExistence(timeout: 5))
        XCTAssertEqual(achievable.label, "It's totally achievable!")
        XCTAssertTrue(app.otherElements["goalChart"].exists)
        let reach = app.staticTexts["goalReach"].label
        let day = try? NSRegularExpression(pattern: "^Lose 26 lb by [A-Z][a-z]{2} \\d{1,2}$")
        XCTAssertNotNil(day?.firstMatch(in: reach, range: NSRange(location: 0, length: reach.utf16.count)))
        XCTAssertEqual(app.staticTexts["goalBudget"].label, "1895")
        app.buttons["goalNext"].tap()

        let part = app.staticTexts["goalPart"]
        XCTAssertTrue(part.waitForExistence(timeout: 5))
        XCTAssertEqual(part.label, "PART 3")
        XCTAssertEqual(app.staticTexts["goalPartTitle"].label, "FITNESS AND DIET")
        XCTAssertFalse(app.staticTexts["goalAchievable"].exists)
        XCTAssertFalse(app.staticTexts["Sedentary"].exists)
        assertNoTrust(app)
    }

    func testMaintainSkipsTargetPaceAndChart() {
        let app = openMainGoal()
        app.buttons["goalShape"].tap()
        XCTAssertTrue(app.buttons["goalNext"].waitForExistence(timeout: 5))
        app.buttons["goalNext"].tap()
        let part = app.staticTexts["goalPart"]
        XCTAssertTrue(part.waitForExistence(timeout: 5))
        XCTAssertEqual(part.label, "PART 3")
        XCTAssertEqual(app.staticTexts["goalPartTitle"].label, "FITNESS AND DIET")
        XCTAssertFalse(app.staticTexts["goalTargetTitle"].exists)
        XCTAssertFalse(app.staticTexts["goalPaceTitle"].exists)
        XCTAssertFalse(app.staticTexts["goalAchievable"].exists)
    }

    private func openMainGoal() -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchEnvironment["MEALIN_UI_TEST"] = "1"
        app.launch()
        XCTAssertTrue(app.staticTexts["startSplash"].waitForExistence(timeout: 8))
        XCTAssertTrue(app.staticTexts["startWelcome"].waitForExistence(timeout: 15))
        app.buttons["startStartNow"].tap()
        XCTAssertTrue(app.staticTexts["profileTitle"].waitForExistence(timeout: 15))
        app.buttons["profileNext"].tap()
        let part = app.staticTexts["profilePart"]
        XCTAssertTrue(part.waitForExistence(timeout: 5))
        XCTAssertEqual(part.label, "PART 2")
        let title = app.staticTexts["goalTitle"]
        XCTAssertTrue(title.waitForExistence(timeout: 15))
        XCTAssertEqual(title.label, "What's your main goal?")
        XCTAssertFalse(app.staticTexts["profilePart"].exists)
        return app
    }

    private func waitLabel(_ element: XCUIElement, _ label: String) {
        let showed = expectation(for: NSPredicate(format: "label == %@", label), evaluatedWith: element)
        XCTAssertEqual(XCTWaiter().wait(for: [showed], timeout: 5), .completed)
    }

    private func assertNoTrust(_ app: XCUIApplication) {
        let trust = app.staticTexts.matching(NSPredicate(format: "label CONTAINS[c] %@", "trust"))
        XCTAssertEqual(trust.count, 0)
    }
}
