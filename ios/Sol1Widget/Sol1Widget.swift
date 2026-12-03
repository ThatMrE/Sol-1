import AppIntents
import SwiftUI
import WidgetKit

/*
 * The widget: nothing but the rings and the number, on the home screen or the lock screen.
 * A habit still waiting on today shows its number quietly with an open bud; tapping it checks in.
 * Anything else opens the app at that tracker.
 */

struct Entry: TimelineEntry {
    let date: Date
    let tracker: Tracker?
}

struct Provider: AppIntentTimelineProvider {
    func placeholder(in context: Context) -> Entry {
        Entry(date: Date(), tracker: Self.sample)
    }

    func snapshot(for configuration: SelectTrackerIntent, in context: Context) async -> Entry {
        Entry(date: Date(), tracker: pick(configuration) ?? Self.sample)
    }

    func timeline(for configuration: SelectTrackerIntent, in context: Context) async -> Timeline<Entry> {
        let t = pick(configuration)
        let now = Date()
        let cal = Calendar.current
        let midnight = cal.startOfDay(for: Day.adding(1, to: now))
        // hourly through the day so a count's rings keep growing, then the new day at midnight
        var entries = [Entry(date: now, tracker: t)]
        var d = cal.nextDate(after: now, matching: DateComponents(minute: 0), matchingPolicy: .nextTime) ?? midnight
        while d < midnight {
            entries.append(Entry(date: d, tracker: t))
            d = d.addingTimeInterval(3600)
        }
        entries.append(Entry(date: midnight, tracker: t))
        return Timeline(entries: entries, policy: .after(midnight))
    }

    private func pick(_ configuration: SelectTrackerIntent) -> Tracker? {
        let list = Store.load()
        if let id = configuration.tracker?.id, let t = list.first(where: { $0.id == id }) { return t }
        return list.first
    }

    /** For the widget gallery: 47 days, the same tree the site shows. */
    static let sample = Tracker(id: "ab12cd34", name: "Sober", type: .COUNT,
                                start: millis(Date().addingTimeInterval(-47 * 86_400 - 5 * 3600)))
}

struct Sol1WidgetView: View {
    let entry: Entry
    @Environment(\.widgetFamily) private var family

    var body: some View {
        let stats = entry.tracker?.stats(entry.date)
        GeometryReader { geo in
            let picture = Image(uiImage: Art.widget(entry.tracker, now: entry.date, size: geo.size))
                .resizable()
                .scaledToFit()
                .frame(width: geo.size.width, height: geo.size.height)
            if let t = entry.tracker, let s = stats, s.waiting {
                Button(intent: CheckInIntent(trackerId: t.id)) { picture }
                    .buttonStyle(.plain)
            } else {
                picture
            }
        }
        .accessibilityElement()
        .accessibilityLabel(entry.tracker.map { t in describe(t, stats!) } ?? "Sol-1. No trackers yet.")
        .widgetURL(URL(string: "sol1://open?id=\(entry.tracker?.id ?? "")"))
        .containerBackground(for: .widget) {
            if isLockScreen { Color.clear } else { Color(red: 0x0D / 255, green: 0x0F / 255, blue: 0x0B / 255) }
        }
    }

    private var isLockScreen: Bool {
        family == .accessoryCircular || family == .accessoryRectangular || family == .accessoryInline
    }
}

struct Sol1Widget: Widget {
    var body: some WidgetConfiguration {
        AppIntentConfiguration(kind: "Sol1Widget", intent: SelectTrackerIntent.self, provider: Provider()) { entry in
            Sol1WidgetView(entry: entry)
        }
        .configurationDisplayName("Sol-1")
        .description("Your day count inside the growth rings of a tree. Nothing else.")
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryCircular, .accessoryRectangular])
    }
}

@main
struct Sol1WidgetBundle: WidgetBundle {
    var body: some Widget {
        Sol1Widget()
    }
}
