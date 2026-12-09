import XCTest

// Eaten 100, burned 40, and remaining 0 are the fixture texts.
// This test reads those texts. It does not subtract calories.

final class HomeScreenTest: XCTestCase {
    func testFixtureStateShowsEatenBurnedAndRemaining() {
        let app = XCUIApplication()
        app.launchArguments.append("-HomeFixture")
        app.launch()

        let eaten = app.staticTexts["homeEaten"]
        XCTAssertTrue(eaten.waitForExistence(timeout: 10))
        XCTAssertEqual(eaten.label, "100")
        XCTAssertEqual(app.staticTexts["homeBurned"].label, "40")
        XCTAssertEqual(app.staticTexts["homeRemaining"].label, "0")
        XCTAssertEqual(app.staticTexts["homeBreakfast"].label, "0")
        XCTAssertEqual(app.staticTexts["homeLunch"].label, "0")
        XCTAssertEqual(app.staticTexts["homeDinner"].label, "0")
        XCTAssertEqual(app.staticTexts["homeSnacks"].label, "0")
        XCTAssertEqual(app.staticTexts["homeWater"].label, "0")

        app.buttons["homeShowDay"].tap()
        let recorded = app.staticTexts["homeRecordedIntent"]
        let showed = expectation(for: NSPredicate(format: "label == %@", "ShowDay"), evaluatedWith: recorded)
        if XCTWaiter().wait(for: [showed], timeout: 2) != .completed {
            app.buttons["homeShowDay"].tap()
            let again = expectation(for: NSPredicate(format: "label == %@", "ShowDay"), evaluatedWith: recorded)
            XCTAssertEqual(XCTWaiter().wait(for: [again], timeout: 5), .completed)
        }

        app.buttons["homeMeal.breakfast"].tap()
        XCTAssertEqual(app.staticTexts["homeRecordedIntent"].label, "breakfast")

        app.buttons["homeMeal.lunch"].tap()
        XCTAssertEqual(app.staticTexts["homeRecordedIntent"].label, "lunch")

        app.buttons["homeMeal.dinner"].tap()
        XCTAssertEqual(app.staticTexts["homeRecordedIntent"].label, "dinner")

        app.buttons["homeMeal.snack"].tap()
        XCTAssertEqual(app.staticTexts["homeRecordedIntent"].label, "snack")

        XCTAssertEqual(app.staticTexts["homeEaten"].label, "100")
        XCTAssertEqual(app.staticTexts["homeBurned"].label, "40")
        XCTAssertEqual(app.staticTexts["homeRemaining"].label, "0")
    }
}
