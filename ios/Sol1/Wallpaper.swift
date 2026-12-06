import AppIntents
import UIKit
import UniformTypeIdentifiers

/*
 * iOS doesn't let an app set or animate the wallpaper. Shortcuts can: this action draws today's
 * tree at the size of the screen, and a daily automation hands it to Set Wallpaper Photo.
 */
struct WallpaperIntent: AppIntent {
    static var title: LocalizedStringResource = "Sol-1 wallpaper"
    static var description = IntentDescription("Draws today's tree at the size of the screen, for Set Wallpaper Photo.")

    @Parameter(title: "Tracker")
    var tracker: TrackerEntity?

    init() {}

    func perform() async throws -> some IntentResult & ReturnsValue<IntentFile> {
        let list = Store.load()
        let t = list.first { $0.id == tracker?.id } ?? list.first
        let (size, scale) = await MainActor.run { (UIScreen.main.bounds.size, UIScreen.main.scale) }
        let data = Art.wallpaper(t, now: Date(), size: size, scale: scale).pngData() ?? Data()
        return .result(value: IntentFile(data: data, filename: "sol-1.png", type: .png))
    }
}

struct Sol1Shortcuts: AppShortcutsProvider {
    static var appShortcuts: [AppShortcut] {
        AppShortcut(
            intent: WallpaperIntent(),
            phrases: ["Make a \(.applicationName) wallpaper"],
            shortTitle: "Wallpaper",
            systemImageName: "photo"
        )
    }
}
