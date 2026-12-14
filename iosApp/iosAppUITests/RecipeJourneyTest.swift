import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Forkue: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
// The titles and the calories are already on the store. This test does not call Forkue.

final class RecipeJourneyTest: XCTestCase {
    func testSeeAllOpensTheCardAndTheBookmarkRemains() {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchArguments.append("-RecipesLocal")
        app.launchEnvironment["MEALIN_UI_TEST"] = "1"
        app.launch()

        XCTAssertTrue(app.staticTexts["startSplash"].waitForExistence(timeout: 8))
        XCTAssertTrue(app.staticTexts["startWelcome"].waitForExistence(timeout: 15))
        let guest = app.buttons["startGuest"]
        let guestTitle = app.staticTexts["startGuestTitle"]
        guest.tap()
        if !guestTitle.waitForExistence(timeout: 5), guest.exists {
            guest.tap()
        }
        XCTAssertTrue(guestTitle.waitForExistence(timeout: 5))
        app.buttons["startLetsGo"].tap()
        XCTAssertTrue(app.staticTexts["startTodayCalories"].waitForExistence(timeout: 15))

        app.tabBars.firstMatch.buttons["Recipes"].tap()
        let title = app.staticTexts["homePlacePageRecipes"]
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertEqual(title.label, "Recipes")
        let row = app.staticTexts["recipe-row-15-minute-garlic-shrimp-linguine"]
        XCTAssertTrue(row.waitForExistence(timeout: 8))
        XCTAssertEqual(row.label, "Garlic Shrimp Linguine")
        XCTAssertEqual(app.staticTexts["recipe-minutes-15-minute-garlic-shrimp-linguine"].label, "25")
        XCTAssertEqual(
            app.staticTexts["recipe-image-15-minute-garlic-shrimp-linguine"].label,
            "https://example.test/shrimp.webp",
        )
        XCTAssertFalse(app.staticTexts["recipe-image-oat-bowl"].exists)

        app.buttons["recipe-see-all"].tap()
        let oat = app.staticTexts["recipe-all-oat-bowl"]
        XCTAssertTrue(oat.waitForExistence(timeout: 8))
        XCTAssertEqual(oat.label, "Oat bowl")
        XCTAssertFalse(app.staticTexts["homePlacePageRecipes"].exists)

        app.buttons["recipe-open-15-minute-garlic-shrimp-linguine"].tap()
        let calories = app.staticTexts["recipe-calories"]
        XCTAssertTrue(calories.waitForExistence(timeout: 8))
        XCTAssertEqual(calories.label, "550")
        XCTAssertEqual(
            app.staticTexts.matching(identifier: "recipe-ingredient").firstMatch.label,
            "12 oz linguine, dried",
        )
        XCTAssertEqual(
            app.staticTexts.matching(identifier: "recipe-diet").firstMatch.label,
            "pescatarian",
        )
        XCTAssertEqual(app.staticTexts["recipe-credit"].label, "Recipe by Forkue")
        XCTAssertEqual(
            app.staticTexts["recipe-url"].label,
            "https://forkue.com/recipe/15-minute-garlic-shrimp-linguine/",
        )

        app.buttons["recipe-bookmark"].tap()
        let saved = app.staticTexts["recipe-saved-title"]
        XCTAssertTrue(saved.waitForExistence(timeout: 8))
        XCTAssertEqual(saved.label, "Garlic Shrimp Linguine")
        let stub = expectation(
            for: NSPredicate(format: "exists == false"),
            evaluatedWith: app.staticTexts["recipe-saved-calories"],
        )
        XCTAssertEqual(XCTWaiter().wait(for: [stub], timeout: 2), .completed)
        let savedCalories = app.staticTexts["recipe-saved-calories"]
        let filled = expectation(for: NSPredicate(format: "label == %@", "550"), evaluatedWith: savedCalories)
        XCTAssertEqual(XCTWaiter().wait(for: [filled], timeout: 8), .completed)

        app.terminate()
        let returned = XCUIApplication()
        returned.launchArguments.append("-RecipesLocal")
        returned.launchEnvironment["MEALIN_UI_TEST"] = "1"
        returned.launch()
        XCTAssertTrue(returned.staticTexts["startTodayCalories"].waitForExistence(timeout: 15))
        returned.tabBars.firstMatch.buttons["Recipes"].tap()
        let again = returned.staticTexts["recipe-saved-title"]
        XCTAssertTrue(again.waitForExistence(timeout: 8))
        XCTAssertEqual(again.label, "Garlic Shrimp Linguine")
    }
}
