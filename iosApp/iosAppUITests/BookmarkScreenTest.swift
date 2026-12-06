import XCTest

// Listed oats is the stub title. Oat bowl is the detail title.
// The other lines are the fields assertOatDetail checks, already on the state.
// This test does not parse JSON and does not add calories.

final class BookmarkScreenTest: XCTestCase {
    func testFixtureShowsStubThenDetail() {
        let app = XCUIApplication()
        app.launchArguments.append("-BookmarkFixture")
        app.launch()

        let title = app.staticTexts["bookmarkTitle"]
        XCTAssertTrue(title.waitForExistence(timeout: 10))
        XCTAssertEqual(title.label, "Listed oats")
        assertStub(app)

        app.buttons["bookmarkBookmark"].tap()
        XCTAssertEqual(app.staticTexts["bookmarkRecordedIntent"].label, "Bookmark 42 Listed oats")
        XCTAssertEqual(app.staticTexts["bookmarkTitle"].label, "Oat bowl")
        assertDetail(app)
    }

    private func assertStub(_ app: XCUIApplication) {
        XCTAssertEqual(shown(app, "bookmarkId"), "42")
        XCTAssertEqual(shown(app, "bookmarkBookmarked"), "true")
        XCTAssertEqual(shown(app, "bookmarkImage"), "")
        XCTAssertEqual(shown(app, "bookmarkCategory"), "")
        XCTAssertEqual(shown(app, "bookmarkTime"), "")
        XCTAssertEqual(shown(app, "bookmarkProcedure"), "")
        XCTAssertEqual(shown(app, "bookmarkProcedure.1"), "")
        XCTAssertEqual(shown(app, "bookmarkNote"), "")
        XCTAssertEqual(shown(app, "bookmarkDiet"), "")
        XCTAssertEqual(shown(app, "bookmarkServingSize"), "")
        XCTAssertEqual(shown(app, "bookmarkServings"), "")
        XCTAssertEqual(shown(app, "bookmarkCalories"), "")
        XCTAssertEqual(shown(app, "bookmarkCaloriesFromFat"), "")
        XCTAssertEqual(shown(app, "bookmarkTotalFat"), "")
        XCTAssertEqual(shown(app, "bookmarkSaturatedFat"), "")
        XCTAssertEqual(shown(app, "bookmarkCholesterol"), "")
        XCTAssertEqual(shown(app, "bookmarkSodium"), "")
        XCTAssertEqual(shown(app, "bookmarkTotalCarbohydrates"), "")
        XCTAssertEqual(shown(app, "bookmarkDietaryFiber"), "")
        XCTAssertEqual(shown(app, "bookmarkSugars"), "")
        XCTAssertEqual(shown(app, "bookmarkProtein"), "")
        XCTAssertEqual(shown(app, "bookmarkVitaminA"), "")
        XCTAssertEqual(shown(app, "bookmarkVitaminC"), "")
        XCTAssertEqual(shown(app, "bookmarkCalcium"), "")
        XCTAssertEqual(shown(app, "bookmarkIron"), "")
        XCTAssertEqual(shown(app, "bookmarkIngredient"), "")
        XCTAssertEqual(shown(app, "bookmarkIngredient.1"), "")
        XCTAssertEqual(shown(app, "bookmarkCountry"), "")
        XCTAssertEqual(shown(app, "bookmarkCategories"), "")
        XCTAssertEqual(shown(app, "bookmarkDifficulty"), "")
        XCTAssertEqual(shown(app, "bookmarkCreatedAt"), "1796558400000")
        XCTAssertEqual(shown(app, "bookmarkUpdatedAt"), "1796558400000")
    }

    private func assertDetail(_ app: XCUIApplication) {
        XCTAssertEqual(shown(app, "bookmarkId"), "42")
        XCTAssertEqual(shown(app, "bookmarkBookmarked"), "true")
        XCTAssertEqual(shown(app, "bookmarkImage"), "https://example.test/oat.jpg")
        XCTAssertEqual(shown(app, "bookmarkCategory"), "Breakfast")
        XCTAssertEqual(shown(app, "bookmarkTime"), "15")
        XCTAssertEqual(shown(app, "bookmarkProcedure"), "Boil")
        XCTAssertEqual(shown(app, "bookmarkProcedure.1"), "Stir")
        XCTAssertEqual(shown(app, "bookmarkNote"), "Serve warm")
        XCTAssertEqual(shown(app, "bookmarkDiet"), "Vegetarian")
        XCTAssertEqual(shown(app, "bookmarkServingSize"), "1 bowl")
        XCTAssertEqual(shown(app, "bookmarkServings"), "2")
        XCTAssertEqual(shown(app, "bookmarkCalories"), "320")
        XCTAssertEqual(shown(app, "bookmarkCaloriesFromFat"), "40")
        XCTAssertEqual(shown(app, "bookmarkTotalFat"), "6")
        XCTAssertEqual(shown(app, "bookmarkSaturatedFat"), "1")
        XCTAssertEqual(shown(app, "bookmarkCholesterol"), "5")
        XCTAssertEqual(shown(app, "bookmarkSodium"), "80")
        XCTAssertEqual(shown(app, "bookmarkTotalCarbohydrates"), "54")
        XCTAssertEqual(shown(app, "bookmarkDietaryFiber"), "8")
        XCTAssertEqual(shown(app, "bookmarkSugars"), "12")
        XCTAssertEqual(shown(app, "bookmarkProtein"), "14")
        XCTAssertEqual(shown(app, "bookmarkVitaminA"), "2")
        XCTAssertEqual(shown(app, "bookmarkVitaminC"), "0")
        XCTAssertEqual(shown(app, "bookmarkCalcium"), "110")
        XCTAssertEqual(shown(app, "bookmarkIron"), "3")
        XCTAssertEqual(shown(app, "bookmarkIngredient"), "Oats")
        XCTAssertEqual(shown(app, "bookmarkIngredient.1"), "Milk")
        XCTAssertEqual(shown(app, "bookmarkCountry"), "Pakistan")
        XCTAssertEqual(shown(app, "bookmarkCategories"), "")
        XCTAssertEqual(shown(app, "bookmarkDifficulty"), "1")
        XCTAssertEqual(shown(app, "bookmarkCreatedAt"), "1796558400000")
        XCTAssertEqual(shown(app, "bookmarkUpdatedAt"), "1796558400000")
    }

    private func shown(_ app: XCUIApplication, _ identifier: String) -> String {
        let element = app.staticTexts[identifier]
        guard element.exists else {
            return ""
        }
        return element.label
    }
}
