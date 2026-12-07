import XCTest

// The budget, the logged calories, and the recipe title are already on the store.
// These tests do not recompute them.

final class JourneysTest: XCTestCase {
    func testFinishesOnboardingFromWater() {
        let app = launch()
        app.buttons["waterOpenOnboarding"].tap()

        let budget = app.staticTexts["onboardingBudget"]
        XCTAssertTrue(budget.waitForExistence(timeout: 10))
        for label in ["MALE", "30", "180", "70 kg", "LooseWeight", "MOSTLY_SEATED", "lb ml cm", "12"] {
            app.buttons[label].tap()
            app.buttons["onboardingNext"].tap()
        }
        XCTAssertEqual(budget.label, "1369")
    }

    func testLogsBananaFromWaterWhileRecipesStayOffline() {
        let app = launch()
        app.buttons["waterOpenFood"].tap()

        let query = app.textFields["foodQuery"]
        XCTAssertTrue(query.waitForExistence(timeout: 10))
        query.tap()
        query.typeText("banana")
        app.buttons["foodSearch"].tap()
        XCTAssertEqual(app.staticTexts["foodName"].label, "Banana")
        app.buttons["foodLog"].tap()
        XCTAssertEqual(app.staticTexts["foodCalories"].label, "89 kcal")
    }

    func testBookmarkStubAppearsBeforeTheDetail() {
        let app = launch()
        app.buttons["waterOpenBookmarks"].tap()

        let open = app.buttons["bookmarkOpen"]
        XCTAssertTrue(open.waitForExistence(timeout: 10))
        open.tap()

        let title = app.staticTexts["bookmarkTitle"]
        let stub = XCTNSPredicateExpectation(
            predicate: NSPredicate(format: "label == %@", "Listed oats"),
            object: title,
        )
        XCTAssertEqual(XCTWaiter().wait(for: [stub], timeout: 5), .completed)
        let detail = XCTNSPredicateExpectation(
            predicate: NSPredicate(format: "label == %@", "Oat bowl"),
            object: title,
        )
        XCTAssertEqual(XCTWaiter().wait(for: [detail], timeout: 10), .completed)
    }

    private func launch() -> XCUIApplication {
        let app = XCUIApplication()
        app.launch()
        XCTAssertTrue(app.buttons["waterOpenOnboarding"].waitForExistence(timeout: 10))
        return app
    }
}
