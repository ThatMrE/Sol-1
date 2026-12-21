import SwiftUI

@main
struct Sol1App: App {
    @StateObject private var trackers: Trackers

    init() {
        // UI tests start from an empty list. The breathing animation is already still, so the
        // runner sees an idle app. Animations themselves stay on: a SwiftUI sheet is presented
        // through them, and turning every animation off drops that first sheet on a cold simulator.
        if Testing.on {
            Store.save([])
        }
        _trackers = StateObject(wrappedValue: Trackers())
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(trackers)
                .preferredColorScheme(.dark)
                .tint(Sol.number)
        }
    }
}

/** The list the app shows, read from the shared store. The widget can change it too. */
final class Trackers: ObservableObject {
    @Published private(set) var list: [Tracker] = Store.load()

    func reload() { list = Store.load() }
    func upsert(_ t: Tracker) { Store.upsert(t); reload() }
    func delete(_ id: String) { Store.delete(id); reload() }
    func toggleToday(_ id: String) { Store.toggleToday(id); reload() }
    func slip(_ id: String) { Store.slip(id); reload() }
}

/** Set by the UI tests with the -uitesting launch argument. */
enum Testing {
    static let on = ProcessInfo.processInfo.arguments.contains("-uitesting")
}

enum Sol {
    static let ground = Color(red: 0x0D / 255, green: 0x0F / 255, blue: 0x0B / 255)
    static let number = Color(red: 0xED / 255, green: 0xE6 / 255, blue: 0xD6 / 255)
    static let surface = Color(red: 0x17 / 255, green: 0x1A / 255, blue: 0x14 / 255)
    static let quiet = Color(red: 0x9A / 255, green: 0x96 / 255, blue: 0x86 / 255)
    static let line = Color(red: 0x3A / 255, green: 0x3D / 255, blue: 0x33 / 255)
}
