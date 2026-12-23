import XCTest

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Settings: docs/decisions/2026-12-15-today-opens-the-settings-destinations.md
// The codes on screen are already stored. This test does not convert a unit.

final class SettingsJourneyTest: XCTestCase {
    func testUnitLanguageAndThemeRemainAfterRestart() {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchArguments.append("-ResetSettingsTheme")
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
        XCTAssertEqual(app.staticTexts["todayTheme"].label, "light")

        tap(app.buttons["todaySettings"], in: app)
        let title = app.staticTexts["todayPageSettings"]
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertEqual(title.label, "Settings")
        XCTAssertEqual(app.staticTexts["settings-height-unit"].label, "cm")
        XCTAssertEqual(app.staticTexts["settings-weight-unit"].label, "lb")
        XCTAssertEqual(app.staticTexts["settings-water-unit"].label, "ml")
        XCTAssertEqual(app.staticTexts["settings-theme"].label, "light")

        openPage(app, button: "settings-open-personal", title: "Personal info")
        XCTAssertEqual(app.staticTexts["settings-gender"].label, "MALE")
        XCTAssertEqual(app.staticTexts["settings-age"].label, "0")
        XCTAssertEqual(app.staticTexts["settings-height"].label, "0")
        XCTAssertEqual(app.staticTexts["settings-height-unit"].label, "cm")
        backToHub(app)

        openPage(app, button: "settings-open-language", title: "Language")
        tap(app.buttons["settings-language-es"], in: app)
        let language = app.staticTexts["settings-language"]
        let spanish = expectation(for: NSPredicate(format: "label == %@", "es"), evaluatedWith: language)
        XCTAssertEqual(XCTWaiter().wait(for: [spanish], timeout: 8), .completed)
        backToHub(app)
        XCTAssertEqual(app.staticTexts["settings-language"].label, "es")

        openPage(app, button: "settings-open-height", title: "Height unit")
        tap(app.buttons["settings-height-ft"], in: app)
        let height = app.staticTexts["settings-height-unit"]
        let feet = expectation(for: NSPredicate(format: "label == %@", "ft"), evaluatedWith: height)
        XCTAssertEqual(XCTWaiter().wait(for: [feet], timeout: 8), .completed)
        backToHub(app)
        XCTAssertEqual(app.staticTexts["settings-height-unit"].label, "ft")

        openPage(app, button: "settings-open-personal", title: "Personal info")
        XCTAssertEqual(app.staticTexts["settings-height-unit"].label, "ft")
        XCTAssertEqual(app.staticTexts["settings-height"].label, "0")
        backToHub(app)

        openPage(app, button: "settings-open-weight-unit", title: "Weight unit")
        tap(app.buttons["settings-weight-kg"], in: app)
        let weight = app.staticTexts["settings-weight-unit"]
        let kilograms = expectation(for: NSPredicate(format: "label == %@", "kg"), evaluatedWith: weight)
        XCTAssertEqual(XCTWaiter().wait(for: [kilograms], timeout: 8), .completed)
        backToHub(app)

        openPage(app, button: "settings-open-weight", title: "Weight settings")
        XCTAssertEqual(app.staticTexts["settings-weight-unit"].label, "kg")
        XCTAssertEqual(app.staticTexts["settings-weight-current"].label, "0")
        XCTAssertEqual(app.staticTexts["settings-weight-target"].label, "0")
        backToHub(app)

        openPage(app, button: "settings-open-water", title: "Water settings")
        XCTAssertEqual(app.staticTexts["settings-water-unit"].label, "ml")
        XCTAssertEqual(app.staticTexts["settings-water-goal"].label, "2000")
        tap(app.buttons["settings-water-oz"], in: app)
        let water = app.staticTexts["settings-water-unit"]
        let ounces = expectation(for: NSPredicate(format: "label == %@", "oz"), evaluatedWith: water)
        XCTAssertEqual(XCTWaiter().wait(for: [ounces], timeout: 8), .completed)
        backToHub(app)
        XCTAssertEqual(app.staticTexts["settings-water-unit"].label, "oz")

        openPage(app, button: "settings-open-theme", title: "Dark mode")
        tap(app.buttons["settings-theme-dark"], in: app)
        let theme = app.staticTexts["settings-theme"]
        let dark = expectation(for: NSPredicate(format: "label == %@", "dark"), evaluatedWith: theme)
        XCTAssertEqual(XCTWaiter().wait(for: [dark], timeout: 8), .completed)
        backToHub(app)
        XCTAssertEqual(app.staticTexts["settings-theme"].label, "dark")

        tapSystemBack(app)
        XCTAssertTrue(app.staticTexts["startTodayCalories"].waitForExistence(timeout: 8))
        XCTAssertEqual(app.staticTexts["todayTheme"].label, "dark")

        app.terminate()
        let returned = XCUIApplication()
        returned.launchEnvironment["MEALIN_UI_TEST"] = "1"
        returned.launch()
        XCTAssertTrue(returned.staticTexts["startTodayCalories"].waitForExistence(timeout: 15))
        XCTAssertEqual(returned.staticTexts["todayTheme"].label, "dark")
        tap(returned.buttons["todaySettings"], in: returned)
        XCTAssertTrue(returned.staticTexts["todayPageSettings"].waitForExistence(timeout: 8))
        XCTAssertEqual(returned.staticTexts["settings-language"].label, "es")
        XCTAssertEqual(returned.staticTexts["settings-height-unit"].label, "ft")
        XCTAssertEqual(returned.staticTexts["settings-weight-unit"].label, "kg")
        XCTAssertEqual(returned.staticTexts["settings-water-unit"].label, "oz")
        XCTAssertEqual(returned.staticTexts["settings-theme"].label, "dark")

        openPage(returned, button: "settings-open-theme", title: "Dark mode")
        tap(returned.buttons["settings-theme-light"], in: returned)
    }

    private func openPage(
        _ app: XCUIApplication,
        button: String,
        title: String,
    ) {
        tap(app.buttons[button], in: app)
        let page = app.staticTexts["settings-page"]
        XCTAssertTrue(page.waitForExistence(timeout: 8))
        XCTAssertEqual(page.label, title)
    }

    private func tapSystemBack(_ app: XCUIApplication) {
        let back = app.navigationBars.buttons.element(boundBy: 0)
        XCTAssertTrue(back.waitForExistence(timeout: 5))
        back.tap()
    }

    private func backToHub(_ app: XCUIApplication) {
        tapSystemBack(app)
        let title = app.staticTexts["todayPageSettings"]
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertEqual(title.label, "Settings")
    }

    private func tap(_ element: XCUIElement, in app: XCUIApplication) {
        XCTAssertTrue(element.waitForExistence(timeout: 8))
        for _ in 0..<4 {
            if element.isHittable {
                element.tap()
                return
            }
            app.swipeUp()
        }
        element.tap()
    }
}
