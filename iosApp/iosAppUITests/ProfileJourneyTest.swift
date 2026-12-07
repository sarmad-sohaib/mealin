import XCTest

// Profile: docs/decisions/2026-12-07-profile-is-one-onboarding-step.md
// The numbers on screen are already on the profile state.
// This test does not convert centimetres, pounds, or a birth year.

final class ProfileJourneyTest: XCTestCase {
    func testProfilePickersThenNextOpensPartTwo() {
        let app = launchFresh()
        XCTAssertTrue(app.staticTexts["startSplash"].waitForExistence(timeout: 5))
        XCTAssertTrue(app.staticTexts["startWelcome"].waitForExistence(timeout: 10))
        app.buttons["startStartNow"].tap()

        let part = app.staticTexts["startPart"]
        XCTAssertTrue(part.waitForExistence(timeout: 5))
        XCTAssertEqual(part.label, "PART 1")
        XCTAssertEqual(app.staticTexts["startPartTitle"].label, "KNOW YOUR BODY")

        let title = app.staticTexts["profileTitle"]
        XCTAssertTrue(title.waitForExistence(timeout: 10))
        XCTAssertEqual(title.label, "Set up your profile details")
        XCTAssertFalse(app.staticTexts["startPart"].exists)
        XCTAssertEqual(
            app.staticTexts["profileSubtitle"].label,
            "We use this information to calculate basal metabolic rate",
        )
        XCTAssertEqual(app.staticTexts["profileGender"].label, "Male")
        XCTAssertEqual(app.staticTexts["profileAge"].label, "26 Years")
        XCTAssertEqual(app.staticTexts["profileHeight"].label, "175 cm")
        XCTAssertEqual(app.staticTexts["profileWeight"].label, "172 lb")
        assertNoTrust(app)

        app.staticTexts["profileGender"].tap()
        let genderTitle = app.staticTexts["profileSheetTitle"]
        XCTAssertTrue(genderTitle.waitForExistence(timeout: 5))
        XCTAssertEqual(genderTitle.label, "How do you identify?")
        app.buttons["profilePickFemale"].tap()
        waitLabel(app.staticTexts["profileGender"], "Female")
        waitLabel(app.staticTexts["profileHeight"], "162 cm")
        waitLabel(app.staticTexts["profileWeight"], "139 lb")

        app.staticTexts["profileAge"].tap()
        let ageTitle = app.staticTexts["profileSheetTitle"]
        XCTAssertTrue(ageTitle.waitForExistence(timeout: 5))
        XCTAssertEqual(ageTitle.label, "How old are you?")
        app.buttons["profileAgePlus"].tap()
        app.buttons["profilePickerDone"].tap()
        waitLabel(app.staticTexts["profileAge"], "27 Years")

        app.staticTexts["profileHeight"].tap()
        let heightTitle = app.staticTexts["profileSheetTitle"]
        XCTAssertTrue(heightTitle.waitForExistence(timeout: 5))
        XCTAssertEqual(heightTitle.label, "Height")
        app.buttons["profileHeightPlus"].tap()
        app.buttons["profilePickerDone"].tap()
        waitLabel(app.staticTexts["profileHeight"], "163 cm")

        app.staticTexts["profileWeight"].tap()
        let weightTitle = app.staticTexts["profileSheetTitle"]
        XCTAssertTrue(weightTitle.waitForExistence(timeout: 5))
        XCTAssertEqual(weightTitle.label, "Set Weight")
        app.buttons["profileWeightPlus"].tap()
        app.buttons["profilePickerDone"].tap()
        waitLabel(app.staticTexts["profileWeight"], "140 lb")

        app.buttons["profileNext"].tap()
        let partTwo = app.staticTexts["profilePart"]
        XCTAssertTrue(partTwo.waitForExistence(timeout: 5))
        XCTAssertEqual(partTwo.label, "PART 2")
        XCTAssertEqual(app.staticTexts["profilePartTitle"].label, "GOAL & FOCUS")
        XCTAssertFalse(app.staticTexts["profileTitle"].exists)
        XCTAssertFalse(app.staticTexts["What's your main goal?"].exists)
        assertNoTrust(app)
    }

    private func waitLabel(_ element: XCUIElement, _ label: String) {
        let showed = expectation(for: NSPredicate(format: "label == %@", label), evaluatedWith: element)
        XCTAssertEqual(XCTWaiter().wait(for: [showed], timeout: 5), .completed)
    }

    private func assertNoTrust(_ app: XCUIApplication) {
        let trust = app.staticTexts.matching(NSPredicate(format: "label CONTAINS[c] %@", "trust"))
        XCTAssertEqual(trust.count, 0)
    }

    private func launchFresh() -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments.append("-FreshInstall")
        app.launchEnvironment["MEALIN_UI_TEST"] = "1"
        app.launch()
        return app
    }
}
