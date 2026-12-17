import XCTest

final class PersistenceSmokeUITests: XCTestCase {

    override func setUpWithError() throws {
        continueAfterFailure = false
    }

    @MainActor
    func testLaunchSettingsNavigationAndDataStorePersistenceAcrossRelaunch() throws {
        let app = XCUIApplication()
        app.launch()

        // 1. Verify main game screen renders with Settings button and Tap to start / game controls.
        let settingsButton = app.buttons["Settings"]
        XCTAssertTrue(settingsButton.waitForExistence(timeout: 15), "Expected Settings button on main game screen")

        let muteButton = app.buttons["Mute"]
        let unmuteButton = app.buttons["Unmute"]
        XCTAssertTrue(
            muteButton.waitForExistence(timeout: 5) || unmuteButton.exists,
            "Expected sound Mute/Unmute button in top bar"
        )

        // 2. Toggle sound mute in top bar (persisted in DataStore `settings.preferences_pb`).
        let wasInitiallyMuted = unmuteButton.exists && !muteButton.exists
        if wasInitiallyMuted {
            unmuteButton.tap()
            XCTAssertTrue(muteButton.waitForExistence(timeout: 5), "Sound button should switch to Mute")
        } else {
            muteButton.tap()
            XCTAssertTrue(unmuteButton.waitForExistence(timeout: 5), "Sound button should switch to Unmute")
        }

        // 3. Open Settings -> Sound & Haptics and verify navigation + sound pack list render cleanly.
        settingsButton.tap()
        let settingsTitle = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label == %@", "Settings"))
            .firstMatch
        XCTAssertTrue(settingsTitle.waitForExistence(timeout: 10), "Expected Settings screen")

        let soundHapticsRow = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Sound & Haptics"))
            .firstMatch
        XCTAssertTrue(soundHapticsRow.waitForExistence(timeout: 5), "Expected Sound & Haptics row")
        soundHapticsRow.tap()

        let standardPack = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Standard"))
            .firstMatch
        XCTAssertTrue(standardPack.waitForExistence(timeout: 5), "Expected Sound & Haptics sound packs list")

        let backButton = app.buttons["Back"]
        XCTAssertTrue(backButton.waitForExistence(timeout: 5), "Expected Back button")
        backButton.tap()
        XCTAssertTrue(settingsTitle.waitForExistence(timeout: 5), "Expected return to Settings")
        backButton.tap()
        XCTAssertTrue(settingsButton.waitForExistence(timeout: 5), "Expected return to main game screen")

        // 4. Cold relaunch and verify DataStore setting survived termination.
        app.terminate()
        app.launch()

        XCTAssertTrue(settingsButton.waitForExistence(timeout: 15), "Expected main screen after cold relaunch")
        if wasInitiallyMuted {
            XCTAssertTrue(
                muteButton.waitForExistence(timeout: 5),
                "Unmuted sound setting must persist across cold relaunch"
            )
        } else {
            XCTAssertTrue(
                unmuteButton.waitForExistence(timeout: 5),
                "Muted sound setting must persist across cold relaunch"
            )
        }
    }
}
