import XCTest

final class WaterScreenTest: XCTestCase {
    func testFixtureStateAndRecordedIntent() {
        let app = XCUIApplication()
        app.launchArguments.append("-WaterFixture")
        app.launch()

        let consumed = app.staticTexts["waterConsumed"]
        XCTAssertTrue(consumed.waitForExistence(timeout: 10))
        XCTAssertEqual(consumed.label, "800 ml")
        XCTAssertEqual(app.staticTexts["waterGoal"].label, "0 ml")
        XCTAssertEqual(app.staticTexts["waterRemaining"].label, "0 ml")

        XCTAssertTrue(app.buttons["waterContainer.2"].exists)
        XCTAssertTrue(app.buttons["waterContainer.9"].exists)

        app.buttons["waterContainer.9"].tap()
        XCTAssertEqual(app.staticTexts["waterRecordedIntent"].label, "SelectContainer 9")

        app.buttons["waterLog"].tap()
        XCTAssertEqual(app.staticTexts["waterRecordedIntent"].label, "LogWater")
        XCTAssertEqual(app.staticTexts["waterConsumed"].label, "800 ml")
    }
}
