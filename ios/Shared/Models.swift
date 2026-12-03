import Foundation

/*
 * The data, the same shape as the Android app's (data/Models.kt), so a tracker means the same
 * thing on both: a count of days since something, or a daily habit with check-ins.
 */

enum TrackerType: String, Codable {
    case COUNT, HABIT
}

/** One logged reset of a COUNT tracker: the streak that ended and how long it lasted. */
struct Reset: Codable, Hashable {
    var start: Int64
    var end: Int64
    var days: Int
}

struct Tracker: Codable, Identifiable, Hashable {
    var id: String
    var name: String
    var type: TrackerType
    /** Epoch millis the count started from (COUNT trackers). */
    var start: Int64 = 0
    var history: [Reset] = []
    /** Local dates ("2026-09-13") with a check-in (HABIT trackers). */
    var checkins: [String] = []

    init(id: String, name: String, type: TrackerType, start: Int64 = 0, history: [Reset] = [], checkins: [String] = []) {
        self.id = id
        self.name = name
        self.type = type
        self.start = start
        self.history = history
        self.checkins = checkins
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decode(String.self, forKey: .id)
        name = try c.decode(String.self, forKey: .name)
        type = try c.decode(TrackerType.self, forKey: .type)
        start = try c.decodeIfPresent(Int64.self, forKey: .start) ?? 0
        history = try c.decodeIfPresent([Reset].self, forKey: .history) ?? []
        checkins = try c.decodeIfPresent([String].self, forKey: .checkins) ?? []
    }
}

let MILESTONES = [1, 3, 7, 14, 21, 30, 60, 90, 100, 180, 200, 365, 500, 730, 1000, 1825, 3650]

struct Milestone {
    let next: Int
    let prev: Int
    let toGo: Int
    let progress: Double
}

func milestone(_ days: Int) -> Milestone {
    let next = MILESTONES.first { $0 > days } ?? ((days / 365 + 1) * 365)
    let prev = MILESTONES.last { $0 <= days } ?? 0
    let p = next == prev ? 1.0 : Double(days - prev) / Double(next - prev)
    return Milestone(next: next, prev: prev, toGo: next - days, progress: min(1, max(0, p)))
}

struct Stats {
    let kind: TrackerType
    /** Days elapsed (COUNT) or current streak length (HABIT). */
    let days: Int
    let hours: Int
    let mins: Int
    let longest: Int
    let total: Int
    let resets: Int
    let doneToday: Bool
    let milestone: Milestone

    /**
     * Age in days for drawing. A count includes the part of the day so far, so its rings keep
     * growing through the day; a habit grows one day per check-in.
     */
    var growth: Double {
        kind == .COUNT ? Double(days) + Double(hours) / 24 + Double(mins) / 1440 : Double(days)
    }

    /** A habit that is still waiting on today shows its number quietly. */
    var waiting: Bool { kind == .HABIT && !doneToday }
}

/** Local calendar days as "yyyy-MM-dd", the key check-ins are stored under. */
enum Day {
    static func key(_ date: Date, calendar: Calendar = .current) -> String {
        let c = calendar.dateComponents([.year, .month, .day], from: date)
        return String(format: "%04d-%02d-%02d", c.year ?? 0, c.month ?? 0, c.day ?? 0)
    }

    static func adding(_ days: Int, to date: Date, calendar: Calendar = .current) -> Date {
        calendar.date(byAdding: .day, value: days, to: date) ?? date.addingTimeInterval(Double(days) * 86_400)
    }
}

func millis(_ date: Date) -> Int64 { Int64((date.timeIntervalSince1970 * 1000).rounded()) }
func date(millis: Int64) -> Date { Date(timeIntervalSince1970: Double(millis) / 1000) }

private let DAY_MS: Int64 = 86_400_000

extension Tracker {
    func stats(_ now: Date = Date()) -> Stats {
        type == .COUNT ? countStats(now) : habitStats(now)
    }

    private func countStats(_ now: Date) -> Stats {
        let ms = max(0, millis(now) - start)
        let days = Int(ms / DAY_MS)
        let rem = ms - Int64(days) * DAY_MS
        let hours = Int(rem / 3_600_000)
        let mins = Int((rem % 3_600_000) / 60_000)
        let longest = max(days, history.map(\.days).max() ?? 0)
        let total = days + history.reduce(0) { $0 + $1.days }
        return Stats(kind: type, days: days, hours: hours, mins: mins, longest: longest, total: total,
                     resets: history.count, doneToday: false, milestone: milestone(days))
    }

    private func habitStats(_ now: Date) -> Stats {
        let set = Set(checkins)
        let doneToday = set.contains(Day.key(now))
        var d = doneToday ? now : Day.adding(-1, to: now)
        var streak = 0
        while set.contains(Day.key(d)) {
            streak += 1
            d = Day.adding(-1, to: d)
        }
        // longest run: walk the sorted keys and count consecutive calendar days
        var longest = 0
        var run = 0
        var prev: String?
        for k in set.sorted() {
            run = (prev.flatMap { p in nextKey(p) } == k) ? run + 1 : 1
            longest = max(longest, run)
            prev = k
        }
        return Stats(kind: type, days: streak, hours: 0, mins: 0, longest: max(longest, streak), total: set.count,
                     resets: 0, doneToday: doneToday, milestone: milestone(streak))
    }

    /** The key of the day after a "yyyy-MM-dd" key, or nil if it does not parse. */
    private func nextKey(_ key: String) -> String? {
        let parts = key.split(separator: "-").compactMap { Int($0) }
        guard parts.count == 3 else { return nil }
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = TimeZone(identifier: "UTC") ?? .current
        guard let day = cal.date(from: DateComponents(year: parts[0], month: parts[1], day: parts[2])) else { return nil }
        return Day.key(Day.adding(1, to: day, calendar: cal), calendar: cal)
    }
}

func plural(_ n: Int, _ word: String) -> String { "\(n) \(word)\(n == 1 ? "" : "s")" }

/** What a screen reader says for a tracker, since the picture itself has no words. */
func describe(_ t: Tracker, _ s: Stats) -> String {
    let count = plural(s.days, "day")
    if t.type == .HABIT && !s.doneToday { return "\(t.name): \(count) in a row. Not checked in today." }
    if t.type == .HABIT { return "\(t.name): \(count) in a row." }
    return "\(t.name): \(count)."
}
