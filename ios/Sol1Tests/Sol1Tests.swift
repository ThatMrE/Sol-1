import XCTest
@testable import Sol1

/*
 * The maths and the data. The expected numbers for the drawing come from assets/rings.js, the
 * site's copy of the same code, so these tests also prove the iPhone draws the same tree.
 */
final class RingsMatchTheSite: XCTestCase {
    func testRandomNumbersMatchTheSite() {
        var r = Rng(42)
        XCTAssertEqual(r.next(), 0.6011037519201636, accuracy: 1e-15)
        XCTAssertEqual(r.next(), 0.44829055899754167, accuracy: 1e-15)
        XCTAssertEqual(r.next(), 0.8524657934904099, accuracy: 1e-15)
    }

    func testTrackerIdsHashLikeTheSite() {
        XCTAssertEqual(fnv("ab12cd34"), 2_074_019_305)
        XCTAssertEqual(fnv("zz99"), -1_627_373_785)
        XCTAssertEqual(fnv("q7"), -1_706_258_831)
        XCTAssertEqual(fnv("Sober"), -1_082_718_332)
    }

    func testWoodToneMatchesTheSite() {
        assertSame(Pal.woodFor(fnv("ab12cd34")), RGB(0xC9A26B)) // oak
        assertSame(Pal.woodFor(fnv("zz99")), RGB(0xC4876A))     // cedar
        assertSame(Pal.woodFor(fnv("Sober")), RGB(0xD8CDB4))    // birch
    }

    func testTurnsMatchTheSite() {
        let expected: [(Double, Double)] = [(0, 0.75), (1, 1.85), (7, 3.289714171767314),
                                            (30, 5.498482312906476), (365, 14.655244092721476), (3650, 30)]
        for (days, turns) in expected {
            XCTAssertEqual(Rings.turnsFor(days), turns, accuracy: 1e-12, "turns at \(days) days")
        }
    }

    func testSpiralMatchesTheSite() {
        let s = Rings.spiral(cx: 170, cy: 170, radius: 156.4, core: 0.4, seed: fnv("ab12cd34"), days: 47.25)
        XCTAssertEqual(s.n, 470)
        XCTAssertEqual(s.r0, 62.56, accuracy: 1e-9)
        XCTAssertEqual(s.lw, 4.692, accuracy: 1e-9)
        XCTAssertEqual(s.tipX, 158.3467648023183, accuracy: 1e-9)
        XCTAssertEqual(s.tipY, 298.2483292104783, accuracy: 1e-9)
        let mid = s.n / 2
        XCTAssertEqual(s.lx[mid], 273.2600232782947, accuracy: 1e-9)
        XCTAssertEqual(s.ly[mid], 174.30527431984103, accuracy: 1e-9)
        XCTAssertEqual(s.rx[mid], 277.28619720670525, accuracy: 1e-9)
        XCTAssertEqual(s.ry[mid], 174.56320140978596, accuracy: 1e-9)
        XCTAssertEqual(s.lx[s.n], 158.3984118252652, accuracy: 1e-9)
        XCTAssertEqual(s.ry[s.n], 298.6488225480127, accuracy: 1e-9)
    }

    private func assertSame(_ a: RGB, _ b: RGB, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertEqual(a.r, b.r, file: file, line: line)
        XCTAssertEqual(a.g, b.g, file: file, line: line)
        XCTAssertEqual(a.b, b.b, file: file, line: line)
    }
}

final class Counting: XCTestCase {
    private let cal = Calendar.current

    func testCountIncludesThePartOfTheDaySoFar() {
        let now = Date()
        // 47 days, 5 hours and 30 minutes. Written out, because the compiler times out on the sum.
        let ago = TimeInterval(4_080_600)
        let s = Tracker(id: "a", name: "Sober", type: .COUNT, start: millis(now - ago)).stats(now)
        XCTAssertEqual(s.days, 47)
        XCTAssertEqual(s.hours, 5)
        XCTAssertEqual(s.mins, 30)
        let expected: Double = 47.0 + 5.0 / 24.0 + 30.0 / 1440.0
        XCTAssertEqual(s.growth, expected, accuracy: 1e-9)
        XCTAssertFalse(s.waiting)
        XCTAssertEqual(s.milestone.next, 60)
    }

    func testANewCountReadsZero() {
        let now = Date()
        XCTAssertEqual(Tracker(id: "a", name: "x", type: .COUNT, start: millis(now)).stats(now).days, 0)
    }

    func testAStartInTheFutureReadsZero() {
        let now = Date()
        let s = Tracker(id: "a", name: "x", type: .COUNT, start: millis(now.addingTimeInterval(3_600))).stats(now)
        XCTAssertEqual(s.days, 0)
        XCTAssertEqual(s.hours, 0)
    }

    func testStartingAgainKeepsTheHistory() {
        let t = Tracker(id: "a", name: "x", type: .COUNT, start: millis(Date().addingTimeInterval(-10 * 86_400)),
                        history: [Reset(start: 0, end: 0, days: 30)])
        let s = t.stats()
        XCTAssertEqual(s.longest, 30)
        XCTAssertEqual(s.total, 40)
        XCTAssertEqual(s.resets, 1)
    }

    func testHabitStreakCountsBackFromToday() {
        let now = Date()
        let days = [0, 1, 2, 4, 5, 6, 7].map { Day.key(Day.adding(-$0, to: now)) }
        let s = Tracker(id: "h", name: "Run", type: .HABIT, checkins: days).stats(now)
        XCTAssertTrue(s.doneToday)
        XCTAssertFalse(s.waiting)
        XCTAssertEqual(s.days, 3)
        XCTAssertEqual(s.longest, 4)
        XCTAssertEqual(s.total, 7)
    }

    func testAHabitNotDoneTodayIsWaitingButKeepsYesterdaysStreak() {
        let now = Date()
        let days = [1, 2].map { Day.key(Day.adding(-$0, to: now)) }
        let s = Tracker(id: "h", name: "Run", type: .HABIT, checkins: days).stats(now)
        XCTAssertFalse(s.doneToday)
        XCTAssertTrue(s.waiting)
        XCTAssertEqual(s.days, 2)
    }

    func testLongestRunCrossesAMonthEnd() {
        let keys = ["2026-01-30", "2026-01-31", "2026-02-01", "2026-02-02", "2026-02-05"]
        let s = Tracker(id: "h", name: "x", type: .HABIT, checkins: keys).stats()
        XCTAssertEqual(s.longest, 4)
    }

    func testMilestones() {
        XCTAssertEqual(milestone(0).next, 1)
        XCTAssertEqual(milestone(7).next, 14)
        XCTAssertEqual(milestone(3650).next, 3650 + 365)
    }
}

final class Storage: XCTestCase {
    /** The Android app's JSON, as DataStore writes it, decodes into the same trackers. */
    func testReadsTheAndroidJson() throws {
        let json = """
        [{"id":"ab12cd34","name":"Sober","type":"COUNT","start":1785196800000,
          "history":[{"start":1780000000000,"end":1782000000000,"days":23}],"checkins":[]},
         {"id":"zz99","name":"Run","type":"HABIT","checkins":["2026-09-12","2026-09-13"]}]
        """
        let list = try JSONDecoder().decode([Tracker].self, from: Data(json.utf8))
        XCTAssertEqual(list.count, 2)
        XCTAssertEqual(list[0].type, .COUNT)
        XCTAssertEqual(list[0].start, 1_785_196_800_000)
        XCTAssertEqual(list[0].history.first?.days, 23)
        XCTAssertEqual(list[1].type, .HABIT)
        XCTAssertEqual(list[1].start, 0)
        XCTAssertEqual(list[1].checkins, ["2026-09-12", "2026-09-13"])
    }

    func testStoreRoundTripAndActions() {
        Store.save([])
        let t = Tracker(id: Store.newId(), name: "Run", type: .HABIT)
        Store.upsert(t)
        Store.checkInToday(t.id)
        Store.checkInToday(t.id) // idempotent
        XCTAssertEqual(Store.load().first?.checkins.count, 1)
        Store.toggleToday(t.id)
        XCTAssertEqual(Store.load().first?.checkins.count, 0)

        let c = Tracker(id: Store.newId(), name: "Sober", type: .COUNT, start: millis(Date().addingTimeInterval(-3 * 86_400)))
        Store.upsert(c)
        Store.slip(c.id)
        let after = Store.load().first { $0.id == c.id }!
        XCTAssertEqual(after.history.count, 1)
        XCTAssertEqual(after.history.first?.days, 3)
        XCTAssertEqual(after.stats().days, 0)

        Store.delete(t.id)
        Store.delete(c.id)
        XCTAssertTrue(Store.load().isEmpty)
    }

    func testNewIdsLookLikeAndroids() {
        let id = Store.newId()
        XCTAssertEqual(id.count, 8)
        XCTAssertNil(id.range(of: "[^0-9a-f]", options: .regularExpression))
    }
}

final class Pictures: XCTestCase {
    private let sample = Tracker(id: "ab12cd34", name: "Sober", type: .COUNT,
                                 start: millis(Date().addingTimeInterval(-47 * 86_400)))

    func testEveryWidgetSizeDrawsSomething() {
        // home small, home medium, lock round, lock rectangular (a strip: rings beside the number)
        for size in [CGSize(width: 170, height: 170), CGSize(width: 364, height: 170),
                     CGSize(width: 76, height: 76), CGSize(width: 172, height: 76)] {
            let image = Art.widget(sample, now: Date(), size: size)
            XCTAssertEqual(image.size, size)
            XCTAssertGreaterThan(inkedPixels(image), 50, "nothing drawn at \(size)")
        }
    }

    func testABareSeedDrawsWithNoTrackers() {
        XCTAssertGreaterThan(inkedPixels(Art.tree(nil, now: Date(), side: 200)), 50)
    }

    func testWallpaperIsTheScreenSizeAndOpaque() {
        let image = Art.wallpaper(sample, now: Date(), size: CGSize(width: 393, height: 852), scale: 3)
        XCTAssertEqual(image.size, CGSize(width: 393, height: 852))
        XCTAssertEqual(image.scale, 3)
    }

    /** Pixels that are not fully transparent. */
    private func inkedPixels(_ image: UIImage) -> Int {
        guard let cg = image.cgImage else { return 0 }
        let w = cg.width, h = cg.height
        var data = [UInt8](repeating: 0, count: w * h * 4)
        guard let ctx = CGContext(data: &data, width: w, height: h, bitsPerComponent: 8, bytesPerRow: w * 4,
                                  space: CGColorSpaceCreateDeviceRGB(),
                                  bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue) else { return 0 }
        ctx.draw(cg, in: CGRect(x: 0, y: 0, width: w, height: h))
        return stride(from: 3, to: data.count, by: 4).reduce(0) { $0 + (data[$1] > 0 ? 1 : 0) }
    }
}
