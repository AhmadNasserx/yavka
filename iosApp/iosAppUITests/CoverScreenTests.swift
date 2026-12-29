import XCTest

/// Checks the cover identity screen, which the iPhone app opens on directly.
final class CoverScreenTests: XCTestCase {
    private var app: XCUIApplication!

    override func setUpWithError() throws {
        continueAfterFailure = false
        app = XCUIApplication()
        app.launch()
    }

    override func tearDownWithError() throws {
        if let run = testRun, !run.hasSucceeded {
            let attachment = XCTAttachment(string: app.debugDescription)
            attachment.name = "debug-description"
            attachment.lifetime = .keepAlways
            add(attachment)
        }
        app = nil
    }

    func testCoverScreenLoads() {
        openCover()
        XCTAssertNotNil(find("Step 4 of 7"), "Step 4 of 7 is not visible")
        XCTAssertNotNil(cardLabel("Male cover"), "Male cover is not on the card")
        keep("cover-start")
    }

    func testShuffleChangesCardText() {
        openCover()
        var snapshots = [cardTexts()]
        for _ in 0..<4 {
            let before = snapshots[snapshots.count - 1]
            guard let shuffle = find("Shuffle the cover") else {
                XCTFail("Shuffle the cover is missing")
                return
            }
            shuffle.tap()
            _ = waitFor(timeout: 3) { self.cardTexts() != before }
            snapshots.append(cardTexts())
        }
        XCTAssertGreaterThan(Set(snapshots).count, 1, "Shuffle did not change the card texts")
        keep("cover-shuffled")
    }

    func testFemaleSwitchShowsOnCard() {
        openCover()
        XCTAssertNotNil(cardLabel("Male cover"), "Male cover is not on the card before the switch")
        // On a short screen the gender buttons start below the visible part of the page.
        let scrolled = genderButton("Female cover") == nil
        if scrolled { app.swipeUp() }
        guard waitFor(timeout: 5, { self.genderButton("Female cover") != nil }),
              let female = genderButton("Female cover") else {
            XCTFail("Female cover button is not below the card")
            return
        }
        female.tap()
        if scrolled { app.swipeDown() }
        let switched = waitFor(timeout: 10) { self.cardLabel("Female cover") != nil }
        XCTAssertTrue(switched, "The card label did not change to Female cover")
        XCTAssertNil(cardLabel("Male cover"), "Male cover is still on the card")
        keep("cover-female")
    }

    func testThisCoverShowsConfirmationAndChooseAgainReturns() {
        openCover()
        guard let thisCover = find("This cover") else {
            XCTFail("This cover button is missing")
            return
        }
        thisCover.tap()
        XCTAssertTrue(waitFor(timeout: 10) { self.find("Choose again") != nil },
                      "Choose again did not appear after This cover")
        XCTAssertTrue(waitFor(timeout: 10) { self.find("Shuffle the cover") == nil },
                      "Shuffle the cover is still visible on the confirmation")
        keep("cover-chosen")

        guard let chooseAgain = find("Choose again") else {
            XCTFail("Choose again disappeared before it could be tapped")
            return
        }
        chooseAgain.tap()
        XCTAssertTrue(waitFor(timeout: 10) { self.find("Shuffle the cover") != nil },
                      "Choose again did not return to the cover step")
    }

    // MARK: - Waiting

    /// The cover is the first screen, so the app is ready once Shuffle the cover is on screen.
    private func openCover() {
        XCTAssertTrue(waitFor(timeout: 60) { self.find("Shuffle the cover") != nil },
                      "Shuffle the cover did not appear within 60 seconds")
    }

    // MARK: - Finding elements

    /// Elements whose label matches exactly, or contains the text when nothing matches exactly.
    /// Results are sorted by position, so the choice never depends on query order.
    private func candidates(_ label: String, matching keep: (XCUIElement) -> Bool = { _ in true }) -> [XCUIElement] {
        var found = all(format: "label == %@", label)
        if found.isEmpty {
            found = all(format: "label CONTAINS %@", label)
        }
        return found
            .filter { $0.exists && keep($0) }
            .sorted { ($0.frame.minY, $0.frame.minX) < ($1.frame.minY, $1.frame.minX) }
    }

    /// The best candidate: the topmost hittable one, otherwise the topmost existing one.
    private func find(_ label: String, matching keep: (XCUIElement) -> Bool = { _ in true }) -> XCUIElement? {
        let found = candidates(label, matching: keep)
        return found.first(where: { $0.isHittable }) ?? found.first
    }

    private func all(format: String, _ value: String) -> [XCUIElement] {
        let query = app.descendants(matching: .any).matching(NSPredicate(format: format, value))
        return (0..<query.count).map { query.element(boundBy: $0) }
    }

    /// Top edge of the shuffle button. The card sits above it and the gender buttons below it.
    private func shuffleTop() -> CGFloat? {
        find("Shuffle the cover")?.frame.minY
    }

    /// A label on the card, which sits above the shuffle button.
    private func cardLabel(_ text: String) -> XCUIElement? {
        guard let limit = shuffleTop() else { return nil }
        return find(text) { $0.frame.minY < limit }
    }

    /// A gender button, which sits below the shuffle button.
    private func genderButton(_ text: String) -> XCUIElement? {
        guard let limit = shuffleTop() else { return nil }
        return find(text) { $0.frame.minY >= limit }
    }

    /// Non-empty labels above the shuffle button. Shuffling changes these texts.
    private func cardTexts() -> Set<String> {
        guard let limit = shuffleTop() else { return [] }
        var texts = Set<String>()
        for element in app.descendants(matching: .any).allElementsBoundByIndex where element.exists {
            let label = element.label
            if !label.isEmpty && element.frame.minY < limit {
                texts.insert(label)
            }
        }
        return texts
    }

    // MARK: - Helpers

    private func keep(_ name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    private func waitFor(timeout: TimeInterval, _ condition: () -> Bool) -> Bool {
        let deadline = Date().addingTimeInterval(timeout)
        while Date() < deadline {
            if condition() { return true }
            Thread.sleep(forTimeInterval: 0.2)
        }
        return condition()
    }
}
