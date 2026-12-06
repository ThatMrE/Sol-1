import Foundation
import WidgetKit

/*
 * All persistence: a JSON list of trackers in the app group's shared defaults, so the app and
 * the widget read and write the same list. Same JSON as the Android app.
 */
enum Store {
    static let group = "group.com.thatmre.sol1"
    private static let key = "trackers"

    private static var defaults: UserDefaults { UserDefaults(suiteName: group) ?? .standard }

    static func load() -> [Tracker] {
        guard let data = defaults.data(forKey: key) else { return [] }
        return (try? JSONDecoder().decode([Tracker].self, from: data)) ?? []
    }

    static func save(_ list: [Tracker]) {
        if let data = try? JSONEncoder().encode(list) {
            defaults.set(data, forKey: key)
        }
        WidgetCenter.shared.reloadAllTimelines()
    }

    static func upsert(_ t: Tracker) {
        var list = load()
        if let i = list.firstIndex(where: { $0.id == t.id }) { list[i] = t } else { list.append(t) }
        save(list)
    }

    static func delete(_ id: String) {
        save(load().filter { $0.id != id })
    }

    /** Habit: toggle today's check-in. */
    static func toggleToday(_ id: String, now: Date = Date()) {
        mutate(id) { t in
            let k = Day.key(now)
            var set = Set(t.checkins)
            if set.contains(k) { set.remove(k) } else { set.insert(k) }
            t.checkins = set.sorted()
        }
    }

    /** Habit: mark today done (idempotent, used by the widget). */
    static func checkInToday(_ id: String, now: Date = Date()) {
        mutate(id) { t in
            t.checkins = Set(t.checkins + [Day.key(now)]).sorted()
        }
    }

    /** Count: log the streak that just ended and restart from now. */
    static func slip(_ id: String, now: Date = Date()) {
        mutate(id) { t in
            let days = t.stats(now).days
            let at = millis(now)
            t.history.append(Reset(start: t.start, end: at, days: days))
            t.start = at
        }
    }

    private static func mutate(_ id: String, _ f: (inout Tracker) -> Void) {
        var list = load()
        guard let i = list.firstIndex(where: { $0.id == id }) else { return }
        f(&list[i])
        save(list)
    }

    static func newId() -> String { String(UUID().uuidString.lowercased().prefix(8)) }
}
