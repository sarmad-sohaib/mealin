import XCTest

// Oat bowl is the list title and the detail title on the recipe fixture.
// Breakfast is a filter choice on that same state. This test does not parse JSON.

final class RecipeScreenTest: XCTestCase {
    func testFixtureStateShowsListTitleAndDetailTitle() {
        let app = XCUIApplication()
        app.launchArguments.append("-RecipeFixture")
        app.launch()

        let listTitle = app.staticTexts["recipeListTitle"]
        XCTAssertTrue(listTitle.waitForExistence(timeout: 10))
        XCTAssertEqual(listTitle.label, "Oat bowl")
        XCTAssertEqual(app.staticTexts["recipeDetailTitle"].label, "Oat bowl")
        XCTAssertEqual(app.staticTexts["recipeFilter"].label, "Breakfast")

        app.buttons["recipeLoadList"].tap()
        XCTAssertEqual(app.staticTexts["recipeRecordedIntent"].label, "LoadList")

        app.buttons["recipeLoadFilters"].tap()
        XCTAssertEqual(app.staticTexts["recipeRecordedIntent"].label, "LoadFilters")

        app.buttons["recipeLoadDetail"].tap()
        XCTAssertEqual(app.staticTexts["recipeRecordedIntent"].label, "LoadDetail")
        XCTAssertEqual(app.staticTexts["recipeListTitle"].label, "Oat bowl")
        XCTAssertEqual(app.staticTexts["recipeDetailTitle"].label, "Oat bowl")
    }
}
