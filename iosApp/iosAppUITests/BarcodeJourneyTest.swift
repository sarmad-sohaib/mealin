import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// The opened name is the catalog row or the stored product. This test does not calculate calories.

final class BarcodeJourneyTest: XCTestCase {
    private let mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"
    private let oatMilkBody = #"{"code":"012345678905","status":1,"product":{"product_name":"Oat milk","brands":"Oats Co","categories":"Drinks","image_url":"https://example.test/oat.jpg","product_quantity":"250","product_quantity_unit":"g","serving_quantity":"100","serving_quantity_unit":"ml","nutriments":{"energy-kcal":45,"proteins":1.0,"carbohydrates":6.5,"fat":1.5,"fiber":0.5,"saturated-fat":0.5,"trans-fat":0.25,"calcium":120.0,"iron":0.25,"magnesium":10.0,"potassium":40.0,"zinc":0.5,"vitamin-a":1.0,"vitamin-b6":0.5,"vitamin-c":2.0,"vitamin-d":0.25,"vitamin-e":0.5,"vitamin-k":0.25,"omega-3":0.25,"omega-6":0.5}}}"#

    func testCatalogHitOpensTheFoodWithoutTheNetwork() {
        let app = launch(code: "000000000002", stamp: true, body: nil)
        openAdd(in: app)
        openScanner(in: app)
        tap(app.buttons["barcodeScan"], in: app)
        let name = app.staticTexts["barcodeFoodName"]
        let shown = expectation(for: NSPredicate(format: "label == %@", mediumBananaName), evaluatedWith: name)
        XCTAssertEqual(XCTWaiter().wait(for: [shown], timeout: 20), .completed)
        XCTAssertFalse(app.staticTexts["barcodeFailure"].exists)
        tap(app.buttons["barcodeLog"], in: app)
        let logged = app.staticTexts["barcodeLoggedCalories"]
        XCTAssertTrue(logged.waitForExistence(timeout: 8))
        XCTAssertTrue(logged.label.hasSuffix(" kcal"))
        let loggedLabel = logged.label

        app.tabBars.buttons["Today"].tap()
        let breakfast = app.staticTexts["todayBreakfast"]
        XCTAssertTrue(breakfast.waitForExistence(timeout: 8))
        XCTAssertNotEqual(breakfast.label, "0")
        XCTAssertEqual(loggedLabel, "\(breakfast.label) kcal")
        XCTAssertEqual(app.staticTexts["todayEaten"].label, breakfast.label)
        XCTAssertEqual(app.staticTexts["todayLunch"].label, "0")
        XCTAssertEqual(app.staticTexts["todayDinner"].label, "0")
        XCTAssertEqual(app.staticTexts["todaySnacks"].label, "0")
    }

    func testMissingCodeUsesTheRecordedProductAndLogsIt() {
        let app = launch(code: "012345678905", stamp: false, body: oatMilkBody)
        let budget = openAdd(in: app)
        openScanner(in: app)
        tap(app.buttons["barcodeScan"], in: app)
        let name = app.staticTexts["barcodeFoodName"]
        let shown = expectation(for: NSPredicate(format: "label == %@", "Oat milk"), evaluatedWith: name)
        XCTAssertEqual(XCTWaiter().wait(for: [shown], timeout: 20), .completed)
        tap(app.buttons["barcodeLog"], in: app)
        let logged = app.staticTexts["barcodeLoggedCalories"]
        XCTAssertTrue(logged.waitForExistence(timeout: 8))
        XCTAssertTrue(logged.label.hasSuffix(" kcal"))
        let loggedLabel = logged.label
        tapSystemBack(app)
        XCTAssertTrue(app.staticTexts["homePlacePageAdd"].waitForExistence(timeout: 8))
        tap(app.buttons["addTabMyFoods"], in: app)
        let shelf = app.staticTexts["addShelf"]
        XCTAssertTrue(shelf.waitForExistence(timeout: 5))
        XCTAssertEqual(shelf.label, "My foods")
        XCTAssertEqual(app.staticTexts["myFoodName"].label, "Oat milk")

        app.tabBars.buttons["Today"].tap()
        let breakfast = app.staticTexts["todayBreakfast"]
        XCTAssertTrue(breakfast.waitForExistence(timeout: 8))
        XCTAssertEqual(loggedLabel, "\(breakfast.label) kcal")
        XCTAssertEqual(app.staticTexts["todayEaten"].label, breakfast.label)
        XCTAssertNotEqual(app.staticTexts["startTodayCalories"].label, budget)
    }

    private func launch(
        code: String,
        stamp: Bool,
        body: String?,
    ) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchArguments.append("-BarcodeCode")
        app.launchArguments.append(code)
        if stamp {
            app.launchArguments.append("-BarcodeStamp")
        }
        if let body {
            app.launchArguments.append("-BarcodeBody")
            app.launchArguments.append(body)
        }
        app.launchEnvironment["MEALIN_UI_TEST"] = "1"
        app.launch()
        return app
    }

    private func openAdd(in app: XCUIApplication) -> String {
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
        let budget = app.staticTexts["startTodayCalories"].label
        app.tabBars.firstMatch.buttons["Add"].tap()
        let title = app.staticTexts["homePlacePageAdd"]
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertEqual(title.label, "Add")
        return budget
    }

    private func openScanner(in app: XCUIApplication) {
        tap(app.buttons["barcodeOpen"], in: app)
        let title = app.staticTexts["barcodeTitle"]
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertEqual(title.label, "Barcode")
        XCTAssertFalse(app.staticTexts["homePlacePageAdd"].exists)
    }

    private func tapSystemBack(_ app: XCUIApplication) {
        let back = app.navigationBars.buttons.element(boundBy: 0)
        XCTAssertTrue(back.waitForExistence(timeout: 5))
        back.tap()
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
