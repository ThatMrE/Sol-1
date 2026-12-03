import AppIntents
import WidgetKit

/*
 * App Intents shared by the app and the widget: which tracker a widget shows, and the check-in
 * a widget runs when it is tapped while a habit is still waiting on today.
 */

struct TrackerEntity: AppEntity {
    let id: String
    let name: String

    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Tracker"
    static var defaultQuery = TrackerQuery()

    var displayRepresentation: DisplayRepresentation { DisplayRepresentation(title: "\(name)") }

    init(id: String, name: String) {
        self.id = id
        self.name = name
    }

    init(_ t: Tracker) {
        self.init(id: t.id, name: t.name)
    }
}

struct TrackerQuery: EntityQuery {
    func entities(for identifiers: [String]) async throws -> [TrackerEntity] {
        Store.load().filter { identifiers.contains($0.id) }.map { TrackerEntity($0) }
    }

    func suggestedEntities() async throws -> [TrackerEntity] {
        Store.load().map { TrackerEntity($0) }
    }

    func defaultResult() async -> TrackerEntity? {
        Store.load().first.map { TrackerEntity($0) }
    }
}

/** The widget's one setting: which tracker it shows. Unset means the first tracker. */
struct SelectTrackerIntent: WidgetConfigurationIntent {
    static var title: LocalizedStringResource = "Show on this widget"
    static var description = IntentDescription("Pick the tracker this widget shows.")

    @Parameter(title: "Tracker")
    var tracker: TrackerEntity?

    init() {}
}

/** Marks today done for a habit. Runs from the widget without opening the app. */
struct CheckInIntent: AppIntent {
    static var title: LocalizedStringResource = "Check in today"
    static var isDiscoverable = false

    @Parameter(title: "Tracker")
    var trackerId: String

    init() {}

    init(trackerId: String) {
        self.trackerId = trackerId
    }

    func perform() async throws -> some IntentResult {
        Store.checkInToday(trackerId)
        return .result()
    }
}
