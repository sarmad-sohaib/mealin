import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Name search: docs/decisions/2026-12-19-open-food-facts-name-search-is-separate.md
// The opened name is the stored product. This test does not calculate calories.
// The recorded body is local. This test does not call Open Food Facts.

final class OpenFoodFactsJourneyTest: XCTestCase {
    private let mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"
    private let oatMilkSearchBody = #"{"count":1,"page":1,"page_size":10,"products":[{"code":"012345678905","product_name":"Oat milk","brands":"Oats Co","categories":"Drinks","product_quantity":250,"product_quantity_unit":"g","serving_quantity":100,"serving_quantity_unit":"ml","nutriments":{"energy-kcal":45,"proteins":1.0,"carbohydrates":6.5,"fat":1.5,"fiber":0.5,"saturated-fat":0.5,"trans-fat":0.25,"calcium":120.0,"iron":0.25,"magnesium":10.0,"potassium":40.0,"zinc":0.5,"vitamin-a":1.0,"vitamin-b6":0.5,"vitamin-c":2.0,"vitamin-d":0.25,"vitamin-e":0.5,"vitamin-k":0.25,"omega-3":0.25,"omega-6":0.5}}]}"#

    func testRecordedProductSavesAsACustomFoodAndLogs() {
        let app = launch(body: oatMilkSearchBody)
        openAdd(in: app)
        let query = app.textFields["addQuery"]
        XCTAssertTrue(query.waitForExistence(timeout: 8))
        query.tap()
        query.typeText("banana medium 7 8 long")
        tap(app.buttons["addSearch"], in: app)
        let catalogHit = catalogBanana(in: app)
        XCTAssertTrue(catalogHit.waitForExistence(timeout: 30))
        query.tap()
        query.typeText(" oat milk")
        tap(app.buttons["addOffSearch"], in: app)
        let hit = app.buttons["addOffHit"]
        XCTAssertTrue(hit.waitForExistence(timeout: 20))
        XCTAssertEqual(hit.label, "Oat milk")
        XCTAssertFalse(app.staticTexts["addOffOffline"].exists)
        tap(hit, in: app)
        let name = app.staticTexts["addFoodName"]
        XCTAssertTrue(name.waitForExistence(timeout: 8))
        XCTAssertEqual(name.label, "Oat milk")
        tap(app.buttons["addLog"], in: app)
        let logged = app.staticTexts["addLoggedCalories"]
        XCTAssertTrue(logged.waitForExistence(timeout: 8))
        XCTAssertTrue(logged.label.hasSuffix(" kcal"))
        let loggedLabel = logged.label

        app.tabBars.buttons["Today"].tap()
        let breakfast = app.staticTexts["todayBreakfast"]
        XCTAssertTrue(breakfast.waitForExistence(timeout: 8))
        XCTAssertNotEqual(breakfast.label, "0")
        XCTAssertEqual(loggedLabel, "\(breakfast.label) kcal")
        XCTAssertEqual(app.staticTexts["todayEaten"].label, breakfast.label)
    }

    func testOfflineSearchKeepsCatalogResultsAndAsksForAConnection() {
        let app = launch(body: nil)
        openAdd(in: app)
        let query = app.textFields["addQuery"]
        XCTAssertTrue(query.waitForExistence(timeout: 8))
        query.tap()
        query.typeText("banana medium 7 8 long")
        tap(app.buttons["addSearch"], in: app)
        let catalogHit = catalogBanana(in: app)
        XCTAssertTrue(catalogHit.waitForExistence(timeout: 30))
        tap(app.buttons["addOffSearch"], in: app)
        let offline = app.staticTexts["addOffOffline"]
        XCTAssertTrue(offline.waitForExistence(timeout: 8))
        XCTAssertEqual(offline.label, "Open Food Facts needs a connection")
        XCTAssertTrue(catalogBanana(in: app).exists)
        XCTAssertFalse(app.buttons["addOffHit"].exists)
    }

    private func catalogBanana(in app: XCUIApplication) -> XCUIElement {
        app.buttons.matching(
            NSPredicate(format: "label == %@", mediumBananaName),
        ).firstMatch
    }

    private func launch(body: String?) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchArguments.append("-OpenFoodFactsLocal")
        if let body {
            app.launchArguments.append("-OpenFoodFactsBody")
            app.launchArguments.append(body)
        }
        app.launchEnvironment["MEALIN_UI_TEST"] = "1"
        app.launch()
        return app
    }

    private func openAdd(in app: XCUIApplication) {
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
        let eaten = app.staticTexts["todayEaten"]
        XCTAssertTrue(eaten.waitForExistence(timeout: 10))
        XCTAssertEqual(eaten.label, "0")
        app.tabBars.firstMatch.buttons["Add"].tap()
        let title = app.staticTexts["homePlacePageAdd"]
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertEqual(title.label, "Add")
    }

    private func tap(_ element: XCUIElement, in app: XCUIApplication) {
        for _ in 0..<6 {
            if element.isHittable {
                element.tap()
                return
            }
            app.swipeUp()
        }
        element.tap()
    }
}
