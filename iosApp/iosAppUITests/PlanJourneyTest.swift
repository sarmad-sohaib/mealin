import XCTest

// Plan: docs/decisions/2026-12-08-plan-pages-stay-on-the-onboarding-store.md
// The numbers on screen are already on the plan state.
// This test does not convert pounds, adjust a date, or call calorieBudget.

final class PlanJourneyTest: XCTestCase {
    func testLoseWeightWritesThePlanAndARestartReadsTheBudget() {
        let app = openActivity(goal: "goalLose")
        XCTAssertEqual(
            app.staticTexts["planActivityDetail"].label,
            "I engage in regular physical activity or exercise a few times a week.",
        )
        app.buttons["planNext"].tap()

        let meals = app.staticTexts["planMealsTitle"]
        XCTAssertTrue(meals.waitForExistence(timeout: 8))
        XCTAssertEqual(meals.label, "How many meals do you have per day?")
        XCTAssertEqual(app.staticTexts["planMealCount"].label, "3 Meals / Day")
        XCTAssertTrue(app.staticTexts["Breakfast, Lunch, Dinner"].exists)
        app.buttons["planNext"].tap()

        let diet = app.staticTexts["planDietQuestion"]
        XCTAssertTrue(diet.waitForExistence(timeout: 8))
        XCTAssertEqual(diet.label, "What best describes the quality of your meals?")
        XCTAssertEqual(app.staticTexts["planDietTitle"].label, "Balanced-ish")
        app.buttons["planNext"].tap()

        let early = app.staticTexts["planEarly"]
        XCTAssertTrue(early.waitForExistence(timeout: 8))
        XCTAssertFalse(early.label.isEmpty)
        XCTAssertTrue(app.descendants(matching: .any)["planChart"].waitForExistence(timeout: 5))
        app.buttons["planNext"].tap()

        let part = app.staticTexts["planPart"]
        XCTAssertTrue(part.waitForExistence(timeout: 8))
        XCTAssertEqual(part.label, "PART 4")
        XCTAssertEqual(app.staticTexts["planPartTitle"].label, "GET YOUR PLAN")
        let beat = app.staticTexts["planBeat"]
        XCTAssertTrue(waitLabel(beat, "500K+", timeout: 12))
        XCTAssertTrue(waitLabel(beat, "24/7", timeout: 8))
        XCTAssertTrue(waitLabel(beat, "4.5+", timeout: 8))
        let budget = app.staticTexts["planBudget"]
        XCTAssertTrue(budget.waitForExistence(timeout: 8))
        XCTAssertFalse(budget.label.isEmpty)
        XCTAssertFalse(app.staticTexts["planWater"].label.isEmpty)
        XCTAssertFalse(app.staticTexts["planDuration"].label.isEmpty)
        XCTAssertFalse(app.staticTexts["planTarget"].label.isEmpty)
        XCTAssertTrue(app.staticTexts["You will reach"].exists)
        XCTAssertFalse(app.staticTexts["GET MY PLAN"].exists)
        XCTAssertFalse(app.staticTexts["Premium"].exists)
        let notification = app.staticTexts.matching(NSPredicate(format: "label CONTAINS[c] %@", "notification"))
        XCTAssertEqual(notification.count, 0)

        let saved = budget.label
        app.terminate()
        let returned = XCUIApplication()
        returned.launchEnvironment["MEALIN_UI_TEST"] = "1"
        returned.launch()
        let today = returned.staticTexts["startTodayCalories"]
        XCTAssertTrue(today.waitForExistence(timeout: 12))
        XCTAssertEqual(today.label, saved)
        XCTAssertFalse(returned.staticTexts["startWelcome"].exists)
    }

    func testMaintainSkipsPredictedWeightAndTheButtonOpensToday() {
        let app = openActivity(goal: "goalShape")
        app.buttons["planNext"].tap()
        XCTAssertTrue(app.staticTexts["planMealsTitle"].waitForExistence(timeout: 8))
        app.buttons["planNext"].tap()
        XCTAssertTrue(app.staticTexts["planDietQuestion"].waitForExistence(timeout: 8))
        app.buttons["planNext"].tap()

        let part = app.staticTexts["planPart"]
        XCTAssertTrue(part.waitForExistence(timeout: 8))
        XCTAssertEqual(part.label, "PART 3")
        XCTAssertEqual(app.staticTexts["planPartTitle"].label, "GET YOUR PLAN")
        XCTAssertFalse(app.staticTexts["planEarly"].exists)
        XCTAssertFalse(app.staticTexts["We predict that you'll reach"].exists)
        let budget = app.staticTexts["planBudget"]
        XCTAssertTrue(budget.waitForExistence(timeout: 20))
        XCTAssertEqual(app.staticTexts["planShape"].label, "Your shape gets better")
        let saved = budget.label
        app.buttons["planOpen"].tap()

        let today = app.staticTexts["startTodayCalories"]
        XCTAssertTrue(today.waitForExistence(timeout: 12))
        XCTAssertEqual(today.label, saved)
        app.terminate()
        let returned = XCUIApplication()
        returned.launchEnvironment["MEALIN_UI_TEST"] = "1"
        returned.launch()
        let again = returned.staticTexts["startTodayCalories"]
        XCTAssertTrue(again.waitForExistence(timeout: 12))
        XCTAssertEqual(again.label, saved)
        XCTAssertFalse(returned.staticTexts["Premium"].exists)
    }

    private func openActivity(goal: String) -> XCUIApplication {
        let app = openMainGoal()
        app.buttons[goal].tap()
        XCTAssertTrue(app.buttons["goalNext"].waitForExistence(timeout: 5))
        app.buttons["goalNext"].tap()
        if goal != "goalShape" {
            XCTAssertTrue(app.staticTexts["goalTargetTitle"].waitForExistence(timeout: 8))
            app.buttons["goalNext"].tap()
            XCTAssertTrue(app.staticTexts["goalPaceTitle"].waitForExistence(timeout: 8))
            app.buttons["goalNext"].tap()
            XCTAssertTrue(app.staticTexts["goalAchievable"].waitForExistence(timeout: 8))
            app.buttons["goalNext"].tap()
        }
        let part = app.staticTexts["goalPart"]
        XCTAssertTrue(part.waitForExistence(timeout: 8))
        XCTAssertEqual(part.label, "PART 3")
        let activity = app.staticTexts["planActivityTitle"]
        XCTAssertTrue(activity.waitForExistence(timeout: 12))
        XCTAssertEqual(activity.label, "Moderately Active")
        return app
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

    private func waitLabel(_ element: XCUIElement, _ label: String, timeout: TimeInterval) -> Bool {
        let showed = expectation(for: NSPredicate(format: "label == %@", label), evaluatedWith: element)
        return XCTWaiter().wait(for: [showed], timeout: timeout) == .completed
    }
}
