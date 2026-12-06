import XCTest

// Water unit oz is the fixture text. This test reads that text.
// It does not convert millilitres.

final class SettingsScreenTest: XCTestCase {
    func testFixtureStateShowsOzAndRecordsUnitIntent() {
        let app = XCUIApplication()
        app.launchArguments.append("-SettingsFixture")
        app.launch()

        let water = app.staticTexts["settingsWaterUnit"]
        XCTAssertTrue(water.waitForExistence(timeout: 10))
        XCTAssertEqual(water.label, "oz")
        XCTAssertEqual(app.staticTexts["settingsWeightUnit"].label, "lb")
        XCTAssertEqual(app.staticTexts["settingsHeightUnit"].label, "cm")
        XCTAssertEqual(app.staticTexts["settingsLanguage"].label, "en")
        XCTAssertEqual(app.staticTexts["settingsHeight"].label, "180")
        XCTAssertEqual(app.staticTexts["settingsAge"].label, "30")
        XCTAssertEqual(app.staticTexts["settingsGender"].label, "MALE")
        XCTAssertEqual(app.staticTexts["settingsActivity"].label, "MOSTLY_SEATED")

        app.buttons["settingsSetWaterUnit"].tap()
        XCTAssertEqual(app.staticTexts["settingsRecordedIntent"].label, "SetWaterUnit oz")

        XCTAssertEqual(app.staticTexts["settingsWaterUnit"].label, "oz")
        XCTAssertEqual(app.staticTexts["settingsLanguage"].label, "en")
        XCTAssertEqual(app.staticTexts["settingsHeight"].label, "180")
    }
}
