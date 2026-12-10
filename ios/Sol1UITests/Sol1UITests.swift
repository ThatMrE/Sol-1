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
        expect(add)
        snap("1 empty")

        add.tap()
        let name = app.textFields["Name"]
        expect(name)
        name.tap()
        name.typeText("Run")
        app.buttons["Daily habit"].tap()
        XCTAssertTrue(app.staticTexts["Check in each day you do it. Miss a day and the count starts again."].exists)
        snap("2 new habit")
        app.buttons["Save"].tap()

        // A habit not yet done today is waiting: its tree says so to a screen reader.
        let waiting = app.buttons["Run: 0 days in a row. Not checked in today."]
        expect(waiting)
        snap("3 habit waiting")

        waiting.tap()
        let checkIn = app.buttons["Check in"]
        expect(checkIn)
        XCTAssertTrue(app.staticTexts["Run"].exists)
        snap("4 sheet")
        checkIn.tap()

        expect(app.buttons["Run: 1 day in a row."])
        snap("5 checked in")
    }

    func testACountStartsAtZeroAndCanStartAgain() {
        app.buttons["Add a tracker"].firstMatch.tap()
        let name = app.textFields["Name"]
        expect(name)
        name.tap()
        name.typeText("Sober")
        XCTAssertTrue(app.buttons["Midnight that day"].exists)
        app.buttons["Save"].tap()

        let tree = app.buttons["Sober: 0 days."]
        expect(tree)
        snap("6 count")

        tree.tap()
        let again = app.buttons["Start again"]
        expect(again)
        XCTAssertTrue(app.buttons["Edit"].exists)
        XCTAssertTrue(app.buttons["Delete"].exists)
        snap("7 count sheet")
        again.tap()

        // The confirmation, then back to zero with one restart logged.
        let confirm = app.alerts["Start again?"]
        expect(confirm)
        snap("8 start again")
        confirm.buttons["Start again"].tap()
        expect(app.buttons["Sober: 0 days."])

        app.buttons["Sober: 0 days."].tap()
        expect(app.staticTexts["Next 1 · longest 0 · total 0 · restarts 1"])
    }

    func testDeletingTheLastTrackerLeavesTheSeed() {
        app.buttons["Add a tracker"].firstMatch.tap()
        let name = app.textFields["Name"]
        expect(name)
        name.tap()
        name.typeText("Tea")
        app.buttons["Save"].tap()

        let tree = app.buttons["Tea: 0 days."]
        expect(tree)
        tree.tap()
        app.buttons["Delete"].tap()
        let confirm = app.alerts["Delete Tea?"]
        expect(confirm)
        confirm.buttons["Delete"].tap()

        expect(app.buttons["Add a tracker"].firstMatch)
        XCTAssertFalse(app.buttons["Tea: 0 days."].exists)
    }

    /**
     * Waits for an element. A simulator on a busy CI machine can take several seconds to settle
     * after a sheet closes, so the wait is generous. If it still is not there, the test keeps a
     * screenshot and the whole element tree before failing, so the failure explains itself.
     */
    private func expect(_ element: XCUIElement, timeout: TimeInterval = 20,
                        file: StaticString = #filePath, line: UInt = #line) {
        if element.waitForExistence(timeout: timeout) { return }
        snap("failure")
        let tree = XCTAttachment(string: app.debugDescription)
        tree.name = "element tree at failure"
        tree.lifetime = .keepAlways
        add(tree)
        XCTFail("not found after \(Int(timeout)) s: \(element)", file: file, line: line)
    }

    private func snap(_ name: String) {
        let shot = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        shot.name = name
        shot.lifetime = .keepAlways
        add(shot)
    }
}
