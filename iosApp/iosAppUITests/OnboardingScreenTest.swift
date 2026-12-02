import XCTest

// The budget is the number this test feeds. This test does not call the budget function.

final class OnboardingScreenTest: XCTestCase {
    func testFinishedStepShowsFedBudgetAndRecordsNext() {
        let app = XCUIApplication()
        app.launchArguments.append("-OnboardingFixture")
        app.launchArguments.append("-OnboardingBudget")
        app.launchArguments.append("1800")
        app.launch()

        let budget = app.staticTexts["onboardingBudget"]
        XCTAssertTrue(budget.waitForExistence(timeout: 10))
        XCTAssertEqual(budget.label, "1800")
        XCTAssertEqual(app.staticTexts["onboardingStep"].label, "Finished")

        app.buttons["onboardingNext"].tap()
        XCTAssertEqual(app.staticTexts["onboardingRecordedIntent"].label, "Next")
        XCTAssertEqual(app.staticTexts["onboardingBudget"].label, "1800")
    }
}
