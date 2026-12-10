import UIKit

/** Pictures of trackers, as images for SwiftUI. Everything is drawn by Rings. */
enum Art {
    /** A tree for the app: rings and number filling a square of side points. */
    static func tree(_ tracker: Tracker?, now: Date, side: CGFloat) -> UIImage {
        render(CGSize(width: side, height: side)) { c in
            if let t = tracker {
                let s = t.stats(now)
                let seed = fnv(t.id)
                Rings.drawRings(c, cx: side / 2, cy: side / 2, radius: side * 0.5 * 0.92, seed: seed,
                                color: Pal.woodFor(seed), days: s.growth, number: String(s.days), dim: s.waiting)
            } else {
                // a bare seed, waiting
                Rings.drawRings(c, cx: side / 2, cy: side / 2, radius: side * 0.5 * 0.92, seed: 7,
                                color: Pal.woods[0], days: 0, number: nil)
            }
        }
    }

    /**
     * A whole widget of the given size in points. No tracker yet draws a bare seed. Drawn at up to
     * 3x like the screen: Android caps widget bitmaps at 720 px, but iOS has no such limit, and
     * the cap left a medium widget at about 2x, soft on a 3x screen and a fraction of a point off.
     */
    static func widget(_ tracker: Tracker?, now: Date, size: CGSize) -> UIImage {
        render(size) { c in
            if let t = tracker {
                let s = t.stats(now)
                let seed = fnv(t.id)
                Rings.drawWidget(c, w: size.width, h: size.height, seed: seed, color: Pal.woodFor(seed),
                                 days: s.growth, number: String(s.days), dim: s.waiting)
            } else {
                Rings.drawWidget(c, w: size.width, h: size.height, seed: 7, color: Pal.woods[0],
                                 days: 0, number: nil, dim: false)
            }
        }
    }

    /**
     * A whole screen for the wallpaper: the ground, and one tree a little below the middle so the
     * clock stays clear. Drawn at the screen's own scale.
     */
    static func wallpaper(_ tracker: Tracker?, now: Date, size: CGSize, scale: CGFloat) -> UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.opaque = true
        format.scale = scale
        return UIGraphicsImageRenderer(size: size, format: format).image { ctx in
            let c = ctx.cgContext
            c.setFillColor(Pal.ground.cg())
            c.fill(CGRect(origin: .zero, size: size))
            let radius = min(size.width, size.height) * 0.5 * 0.78
            let cx = size.width / 2, cy = size.height * 0.56
            if let t = tracker {
                let s = t.stats(now)
                let seed = fnv(t.id)
                Rings.drawRings(c, cx: cx, cy: cy, radius: radius, seed: seed, color: Pal.woodFor(seed),
                                days: s.growth, number: String(s.days), dim: s.waiting)
            } else {
                Rings.drawRings(c, cx: cx, cy: cy, radius: radius, seed: 7, color: Pal.woods[0], days: 0, number: nil)
            }
        }
    }

    private static func render(_ size: CGSize, maxPixels: CGFloat = 1200, draw: (CGContext) -> Void) -> UIImage {
        guard size.width > 0, size.height > 0 else { return UIImage() }
        let format = UIGraphicsImageRendererFormat()
        format.opaque = false
        format.scale = min(3, maxPixels / max(size.width, size.height))
        return UIGraphicsImageRenderer(size: size, format: format).image { ctx in draw(ctx.cgContext) }
    }
}
