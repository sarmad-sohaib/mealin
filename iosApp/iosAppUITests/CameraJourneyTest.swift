import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Camera: docs/decisions/2026-12-11-add-opens-camera-and-describe.md
// The opened name is the recognizer result. This test does not calculate calories.

final class CameraJourneyTest: XCTestCase {
    private let oatsName = "Oats and milk"

    func testDescribeShowsTheFoodAndLogsIt() {
        let app = launch()
        openAdd(in: app)
        openCamera(in: app, identifier: "describeOpen")
        let field = app.textFields["cameraPrompt"]
        XCTAssertTrue(field.waitForExistence(timeout: 8))
        field.tap()
        field.typeText("oats and milk")
        tap(app.buttons["cameraAnalyze"], in: app)
        let name = app.staticTexts["cameraFoodName"]
        let shown = expectation(for: NSPredicate(format: "label == %@", oatsName), evaluatedWith: name)
        XCTAssertEqual(XCTWaiter().wait(for: [shown], timeout: 20), .completed)
        XCTAssertFalse(app.staticTexts["cameraFailure"].exists)
        tap(app.buttons["cameraLog"], in: app)
        let logged = app.staticTexts["cameraLoggedCalories"]
        XCTAssertTrue(logged.waitForExistence(timeout: 8))
        XCTAssertTrue(logged.label.hasSuffix(" kcal"))
        let loggedLabel = logged.label

        openToday(in: app)
        let breakfast = app.staticTexts["todayBreakfast"]
        XCTAssertTrue(breakfast.waitForExistence(timeout: 8))
        XCTAssertNotEqual(breakfast.label, "0")
        XCTAssertEqual(loggedLabel, "\(breakfast.label) kcal")
        XCTAssertEqual(app.staticTexts["todayEaten"].label, breakfast.label)
        XCTAssertEqual(app.staticTexts["todayLunch"].label, "0")
        XCTAssertEqual(app.staticTexts["todayDinner"].label, "0")
        XCTAssertEqual(app.staticTexts["todaySnacks"].label, "0")
    }

    func testScanSendsThePhotoAndLogsTheFood() {
        let app = launch()
        openAdd(in: app)
        openCamera(in: app, identifier: "cameraOpen")
        tap(app.buttons["cameraScan"], in: app)
        let name = app.staticTexts["cameraFoodName"]
        let shown = expectation(for: NSPredicate(format: "label == %@", oatsName), evaluatedWith: name)
        XCTAssertEqual(XCTWaiter().wait(for: [shown], timeout: 20), .completed)
        XCTAssertFalse(app.staticTexts["cameraFailure"].exists)
        tap(app.buttons["cameraLog"], in: app)
        let logged = app.staticTexts["cameraLoggedCalories"]
        XCTAssertTrue(logged.waitForExistence(timeout: 8))
        XCTAssertTrue(logged.label.hasSuffix(" kcal"))
        let loggedLabel = logged.label

        openToday(in: app)
        let breakfast = app.staticTexts["todayBreakfast"]
        XCTAssertTrue(breakfast.waitForExistence(timeout: 8))
        XCTAssertNotEqual(breakfast.label, "0")
        XCTAssertEqual(loggedLabel, "\(breakfast.label) kcal")
        XCTAssertEqual(app.staticTexts["todayEaten"].label, breakfast.label)
    }

    private func launch() -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchArguments.append("-CameraFixed")
        app.launchEnvironment["MEALIN_UI_TEST"] = "1"
        app.launch()
        return app
    }

    private func openToday(in app: XCUIApplication) {
        let keyboard = app.keyboards.firstMatch
        if keyboard.exists {
            let labels = ["Done", "done", "Return", "return", "Continue"]
            var dismissed = false
            for label in labels {
                let key = keyboard.buttons[label]
                if key.exists {
                    key.tap()
                    dismissed = true
                    break
                }
            }
            if !dismissed {
                app.buttons["cameraHeading"].tap()
            }
        }
        let today = app.tabBars.buttons["Today"]
        XCTAssertTrue(today.waitForExistence(timeout: 5))
        if !today.isHittable {
            app.swipeDown()
        }
        today.tap()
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

    private func openCamera(in app: XCUIApplication, identifier: String) {
        tap(app.buttons[identifier], in: app)
        let title = app.staticTexts["cameraHeading"]
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertEqual(title.label, "Camera")
        XCTAssertFalse(app.staticTexts["homePlacePageAdd"].exists)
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
