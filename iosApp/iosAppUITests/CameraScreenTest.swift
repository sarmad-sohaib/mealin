import XCTest

// Oats and milk is combined_food_name on the recorded recognizer body.
// The describe prompt is the text FoodRecognizerTest posts.
// The scan bytes are the photo payload that test posts.
// This test does not open a camera, does not parse JSON, and does not recompute calories.

final class CameraScreenTest: XCTestCase {
    func testDescribeShowsFixtureFoodName() {
        let app = XCUIApplication()
        app.launchArguments.append("-CameraFixture")
        app.launch()

        let field = app.textFields["cameraDescribe"]
        XCTAssertTrue(field.waitForExistence(timeout: 10))
        XCTAssertEqual(shown(app, "cameraFoodName"), "")

        field.tap()
        field.typeText("oats and milk")
        app.buttons["cameraAnalyze"].tap()

        XCTAssertEqual(app.staticTexts["cameraRecordedIntent"].label, "Describe oats and milk")
        let name = app.staticTexts["cameraFoodName"]
        let showed = NSPredicate(format: "label == %@", "Oats and milk")
        let expectation = XCTNSPredicateExpectation(predicate: showed, object: name)
        wait(for: [expectation], timeout: 10)

        app.buttons["cameraScan"].tap()
        XCTAssertEqual(app.staticTexts["cameraRecordedIntent"].label, "Scan 1 2 3")
        XCTAssertEqual(app.staticTexts["cameraFoodName"].label, "Oats and milk")
    }

    private func shown(_ app: XCUIApplication, _ identifier: String) -> String {
        let element = app.staticTexts[identifier]
        guard element.exists else {
            return ""
        }
        return element.label
    }
}
