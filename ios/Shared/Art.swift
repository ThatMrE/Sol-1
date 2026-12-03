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

    /** A whole widget of the given size in points. No tracker yet draws a bare seed. */
    static func widget(_ tracker: Tracker?, now: Date, size: CGSize) -> UIImage {
        render(size, maxPixels: 720) { c in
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

    private static func render(_ size: CGSize, maxPixels: CGFloat = 1200, draw: (CGContext) -> Void) -> UIImage {
        guard size.width > 0, size.height > 0 else { return UIImage() }
        let format = UIGraphicsImageRendererFormat()
        format.opaque = false
        format.scale = min(3, maxPixels / max(size.width, size.height))
        return UIGraphicsImageRenderer(size: size, format: format).image { ctx in draw(ctx.cgContext) }
    }
}
