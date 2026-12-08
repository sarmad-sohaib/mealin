import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// The five places are Today, Activities, Add, Recipes, and Progress.
// Add sits between Activities and Recipes.
// The calorie number on Today is the one already on screen.
// This test does not add or clamp that number.

final class FiveTabsJourneyTest: XCTestCase {
    func testFivePlacesOpenAndReturnToToday() {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchEnvironment["MEALIN_UI_TEST"] = "1"
        app.launch()

        XCTAssertTrue(app.staticTexts["startSplash"].waitForExistence(timeout: 8))
        XCTAssertTrue(app.staticTexts["startWelcome"].waitForExistence(timeout: 15))
        XCTAssertFalse(app.tabBars.firstMatch.exists)
        app.buttons["startGuest"].tap()
        XCTAssertTrue(app.staticTexts["startGuestTitle"].waitForExistence(timeout: 5))
        XCTAssertFalse(app.tabBars.firstMatch.exists)
        app.buttons["startLetsGo"].tap()

        let calories = app.staticTexts["startTodayCalories"]
        XCTAssertTrue(calories.waitForExistence(timeout: 10))
        let chosen = calories.label
        XCTAssertFalse(chosen.isEmpty)

        let labels = ["Today", "Activities", "Add", "Recipes", "Progress"]
        let bar = app.tabBars.firstMatch
        XCTAssertTrue(bar.waitForExistence(timeout: 5))
        var previous = CGFloat(-1)
        for label in labels {
            let button = bar.buttons[label]
            XCTAssertTrue(button.waitForExistence(timeout: 5))
            XCTAssertGreaterThan(button.frame.midX, previous)
            previous = button.frame.midX
        }

        openAndReturn(
            app: app,
            label: "Activities",
            page: "homePlacePageActivities",
            calories: chosen,
        )
        openAndReturn(
            app: app,
            label: "Add",
            page: "homePlacePageAdd",
            calories: chosen,
        )
        openAndReturn(
            app: app,
            label: "Recipes",
            page: "homePlacePageRecipes",
            calories: chosen,
        )
        openAndReturn(
            app: app,
            label: "Progress",
            page: "homePlacePageProgress",
            calories: chosen,
        )
    }

    private func openAndReturn(
        app: XCUIApplication,
        label: String,
        page: String,
        calories: String,
    ) {
        let bar = app.tabBars.firstMatch
        bar.buttons[label].tap()
        let pageText = app.staticTexts[page]
        XCTAssertTrue(pageText.waitForExistence(timeout: 5))
        XCTAssertEqual(pageText.label, label)
        XCTAssertFalse(app.staticTexts["startTodayCalories"].isHittable)
        bar.buttons["Today"].tap()
        let today = app.staticTexts["startTodayCalories"]
        XCTAssertTrue(today.waitForExistence(timeout: 5))
        XCTAssertEqual(today.label, calories)
        XCTAssertTrue(today.isHittable)
    }
}
