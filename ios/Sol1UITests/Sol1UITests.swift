import XCTest

/*
 * Drives the app the way a person would, on a simulator, and keeps a screenshot of each step.
 * The app is launched with -uitesting, which starts it with no trackers and no animation.
 */
final class UsingTheApp: XCTestCase {
    private var app: XCUIApplication!

    override func setUp() {
        continueAfterFailure = false
        app = XCUIApplication()
        app.launchArguments = ["-uitesting"]
        app.launch()
    }

    func testAHabitFromEmptyToCheckedIn() {
        // An empty app is a bare seed and a plus, both of which add a tracker.
        let add = app.buttons["Add a tracker"].firstMatch
        XCTAssertTrue(add.waitForExistence(timeout: 10))
        snap("1 empty")

        add.tap()
        let name = app.textFields["Name"]
        XCTAssertTrue(name.waitForExistence(timeout: 5))
        name.tap()
        name.typeText("Run")
        app.buttons["Daily habit"].tap()
        XCTAssertTrue(app.staticTexts["Check in each day you do it. Miss a day and the count starts again."].exists)
        snap("2 new habit")
        app.buttons["Save"].tap()

        // A habit not yet done today is waiting: its tree says so to a screen reader.
        let waiting = app.buttons["Run: 0 days in a row. Not checked in today."]
        XCTAssertTrue(waiting.waitForExistence(timeout: 5))
        snap("3 habit waiting")

        waiting.tap()
        let checkIn = app.buttons["Check in"]
        XCTAssertTrue(checkIn.waitForExistence(timeout: 5))
        XCTAssertTrue(app.staticTexts["Run"].exists)
        snap("4 sheet")
        checkIn.tap()

        XCTAssertTrue(app.buttons["Run: 1 day in a row."].waitForExistence(timeout: 5))
        snap("5 checked in")
    }

    func testACountStartsAtZeroAndCanStartAgain() {
        app.buttons["Add a tracker"].firstMatch.tap()
        let name = app.textFields["Name"]
        XCTAssertTrue(name.waitForExistence(timeout: 5))
        name.tap()
        name.typeText("Sober")
        XCTAssertTrue(app.buttons["Midnight that day"].exists)
        app.buttons["Save"].tap()

        let tree = app.buttons["Sober: 0 days."]
        XCTAssertTrue(tree.waitForExistence(timeout: 5))
        snap("6 count")

        tree.tap()
        let again = app.buttons["Start again"]
        XCTAssertTrue(again.waitForExistence(timeout: 5))
        XCTAssertTrue(app.buttons["Edit"].exists)
        XCTAssertTrue(app.buttons["Delete"].exists)
        snap("7 count sheet")
        again.tap()

        // The confirmation, then back to zero with one restart logged.
        let confirm = app.alerts["Start again?"]
        XCTAssertTrue(confirm.waitForExistence(timeout: 5))
        snap("8 start again")
        confirm.buttons["Start again"].tap()
        XCTAssertTrue(app.buttons["Sober: 0 days."].waitForExistence(timeout: 5))

        app.buttons["Sober: 0 days."].tap()
        XCTAssertTrue(app.staticTexts["Next 1 · longest 0 · total 0 · restarts 1"].waitForExistence(timeout: 5))
    }

    func testDeletingTheLastTrackerLeavesTheSeed() {
        app.buttons["Add a tracker"].firstMatch.tap()
        let name = app.textFields["Name"]
        XCTAssertTrue(name.waitForExistence(timeout: 5))
        name.tap()
        name.typeText("Tea")
        app.buttons["Save"].tap()

        let tree = app.buttons["Tea: 0 days."]
        XCTAssertTrue(tree.waitForExistence(timeout: 5))
        tree.tap()
        app.buttons["Delete"].tap()
        let confirm = app.alerts["Delete Tea?"]
        XCTAssertTrue(confirm.waitForExistence(timeout: 5))
        confirm.buttons["Delete"].tap()

        XCTAssertTrue(app.buttons["Add a tracker"].firstMatch.waitForExistence(timeout: 5))
        XCTAssertFalse(app.buttons["Tea: 0 days."].exists)
    }

    private func snap(_ name: String) {
        let shot = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        shot.name = name
        shot.lifetime = .keepAlways
        add(shot)
    }
}
