import XCTest

// Banana and 89 kcal are the fixture on the screen. This test does not calculate calories.

final class FoodLogScreenTest: XCTestCase {
    func testFixtureStateShowsBananaAndRecordsLog() {
        let app = XCUIApplication()
        app.launchArguments.append("-FoodFixture")
        app.launch()

        let name = app.staticTexts["foodName"]
        XCTAssertTrue(name.waitForExistence(timeout: 10))
        XCTAssertEqual(name.label, "Banana")
        XCTAssertEqual(app.staticTexts["foodCalories"].label, "89 kcal")

        app.buttons["foodLog"].tap()
        XCTAssertEqual(app.staticTexts["foodRecordedIntent"].label, "LogMeal")
        XCTAssertEqual(app.staticTexts["foodCalories"].label, "89 kcal")
    }
}
