import XCTest

// The budget, the logged calories, and the recipe title are already on the store.
// These tests do not recompute them.

final class JourneysTest: XCTestCase {
    func testFinishesOnboardingFromWater() {
        let app = launch()
        tap(app.buttons["waterOpenOnboarding"], in: app)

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
        tap(app.buttons["waterOpenFood"], in: app)

        let query = app.textFields["foodQuery"]
        XCTAssertTrue(query.waitForExistence(timeout: 10))
        query.tap()
        query.typeText("banana medium 7 8 long")
        app.buttons["foodSearch"].tap()
        let name = app.staticTexts.matching(identifier: "foodName").firstMatch
        XCTAssertTrue(name.waitForExistence(timeout: 20))
        XCTAssertEqual(name.label, "Banana, Medium, 7\" - 7 7/8\" Long")
        app.buttons["foodLog"].tap()
        let calories = app.staticTexts["foodCalories"]
        XCTAssertTrue(calories.waitForExistence(timeout: 10))
        XCTAssertEqual(calories.label, "105 kcal")
    }

    func testLoggedWaterIsStillThereAfterRelaunch() {
        let app = launch()
        let consumed = app.staticTexts["waterConsumed"]
        let before = consumed.label
        tap(app.buttons["waterLog"], in: app)
        let changed = XCTNSPredicateExpectation(
            predicate: NSPredicate(format: "label != %@", before),
            object: consumed,
        )
        XCTAssertEqual(XCTWaiter().wait(for: [changed], timeout: 10), .completed)
        let saved = consumed.label
        app.terminate()
        let reopened = launch()
        XCTAssertEqual(reopened.staticTexts["waterConsumed"].label, saved)
    }

    func testBookmarkStubAppearsBeforeTheDetail() {
        let app = launch()
        tap(app.buttons["waterOpenBookmarks"], in: app)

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
        app.launchArguments.append("-OpenWater")
        app.launch()
        XCTAssertTrue(app.buttons["waterOpenOnboarding"].waitForExistence(timeout: 10))
        return app
    }

    private func tap(_ element: XCUIElement, in app: XCUIApplication) {
        for _ in 0..<8 {
            if element.isHittable {
                element.tap()
                return
            }
            app.swipeUp()
        }
        element.tap()
    }
}
