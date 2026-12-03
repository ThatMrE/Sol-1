import CoreGraphics
import CoreText
import Foundation

/*
 * Sol-1 tree rings, on Core Graphics.
 *
 * The whole picture is one thing: a single spiral of growth rings with the day count at its heart.
 * The spiral gets longer every day. For the first month the trunk grows outward; after that the
 * rings pack closer, the way a tree's do. Each tracker id seeds its own slightly irregular shape.
 *
 * This is a line-for-line port of assets/rings.js on the site (and art/Rings.kt on Android). It
 * uses the same seeded random numbers in the same order, so a tracker looks the same on the site,
 * on Android and on iOS. Keep them in step: same call order, same constants.
 *
 * Coordinates are y-down, as in UIKit drawing and on a web canvas.
 */

// ---------- deterministic randomness ----------

/** FNV-1a, 32 bit, over UTF-16 code units, like the site's hash(). */
func fnv(_ s: String) -> Int32 {
    var h: UInt32 = 0x811c_9dc5
    for u in s.utf16 {
        h ^= UInt32(u)
        h = h &* 0x0100_0193
    }
    return Int32(bitPattern: h)
}

/**
 * mulberry32. Same sequence as the site's rng(): for seed 42 the first values are
 * 0.6011037519201636, 0.44829055899754167, 0.8524657934904099.
 */
struct Rng {
    private var a: UInt32

    init(_ seed: Int32) { a = UInt32(bitPattern: seed) }

    mutating func next() -> Double {
        a = a &+ 0x6d2b_79f5
        var t = (a ^ (a >> 15)) &* (1 | a)
        t = (t &+ ((t ^ (t >> 7)) &* (61 | t))) ^ t
        return Double(t ^ (t >> 14)) / 4_294_967_296.0
    }
}

// ---------- palette and type ----------

struct RGB {
    let r: CGFloat, g: CGFloat, b: CGFloat

    init(_ hex: UInt32) {
        r = CGFloat((hex >> 16) & 0xff) / 255
        g = CGFloat((hex >> 8) & 0xff) / 255
        b = CGFloat(hex & 0xff) / 255
    }

    func cg(_ alpha: CGFloat = 1) -> CGColor {
        CGColor(srgbRed: r, green: g, blue: b, alpha: alpha)
    }
}

enum Pal {
    static let ground = RGB(0x0D0F0B)
    static let number = RGB(0xEDE6D6)
    /** Birch, oak, moss, cedar. */
    static let woods = [RGB(0xD8CDB4), RGB(0xC9A26B), RGB(0x9DB07A), RGB(0xC4876A)]

    static func woodFor(_ seed: Int32) -> RGB { woods[Int(UInt32(bitPattern: seed) & 3)] }
}

/** The one typeface: Fraunces Light, for the number. Shipped in both the app and the widget. */
enum NumberFace {
    private static let descriptor: CTFontDescriptor? = {
        guard let url = Bundle.main.url(forResource: "Fraunces-Light", withExtension: "ttf"),
              let list = CTFontManagerCreateFontDescriptorsFromURL(url as CFURL) as? [CTFontDescriptor]
        else { return nil }
        return list.first
    }()

    static func font(_ size: CGFloat) -> CTFont {
        if let d = descriptor { return CTFontCreateWithFontDescriptor(d, size, nil) }
        return CTFontCreateWithName("Georgia" as CFString, size, nil)
    }
}

// ---------- the rings ----------

enum Rings {
    private static let TAU = Double.pi * 2
    private static let MAX_TURNS = 30.0
    /** Turns of the spiral that fit before the rings start packing closer. */
    private static let OPEN_TURNS = 6.0
    private static let PER_TURN = 72.0
    /** How lumpy the outline is, and how far the heart sits off centre, as shares of the radius. */
    private static let WOBBLE = 0.075
    private static let LEAN = 0.14

    /** How many times the spiral has wound after this many days. Days may be fractional. */
    static func turnsFor(_ days: Double) -> Double {
        min(MAX_TURNS, 0.75 + 1.1 * pow(max(0, days), 0.43))
    }

    private static func smooth(_ x: Double) -> Double {
        let t = min(1, max(0, x))
        return t * t * (3 - 2 * t)
    }

    struct Spiral {
        let n: Int
        let lx: [Double], ly: [Double], rx: [Double], ry: [Double]
        let tipX: Double, tipY: Double
        let lw: Double
        let r0: Double
    }

    /**
     * The spiral as a ribbon: two edges of points, plus where its growing tip is.
     * radius is the outer radius available, core is the share of it kept clear for the number.
     *
     * Three things keep it from looking drawn with a compass, all seeded by the tracker:
     * the outline is lumpy and the lumps carry from one ring to the next; good and lean years
     * make the rings wider and narrower; and the rings lean to one side, away from the heart.
     */
    static func spiral(cx: Double, cy: Double, radius: Double, core: Double, seed: Int32, days: Double) -> Spiral {
        var r = Rng(seed)
        var amp = [Double](), ph = [Double](), drift = [Double]()
        var sum = 0.0
        for k in 1...5 {
            let a = (0.5 + r.next()) / Double(k)
            amp.append(a)
            sum += a
            ph.append(r.next() * TAU)
            drift.append((r.next() - 0.5) * 0.5)
        }
        for k in 0..<5 { amp[k] /= sum }
        let g1 = r.next() * TAU
        let g2 = r.next() * TAU
        let lean = r.next() * TAU
        let wp = r.next() * TAU

        // growth rate through the years, and its running total (the integral of rate)
        let a1 = 0.5, f1 = 1.9, a2 = 0.3, f2 = 0.7
        func rate(_ t: Double) -> Double { 1 + a1 * sin(f1 * t + g1) + a2 * sin(f2 * t + g2) }
        func grown(_ t: Double) -> Double {
            t + (a1 * (cos(g1) - cos(f1 * t + g1))) / f1 + (a2 * (cos(g2) - cos(f2 * t + g2))) / f2
        }

        let turns = turnsFor(days)
        let r0 = radius * core
        let band = ((radius * 0.97) / (1 + WOBBLE) - r0) / (1 + LEAN)
        let spacing = band / max(OPEN_TURNS, grown(turns))
        let n = max(8, Int((turns * PER_TURN).rounded(.up)))
        let lx0 = cos(lean), ly0 = sin(lean)

        var px = [Double](repeating: 0, count: n + 1)
        var py = px, pw = px
        var lw = 0.0
        for i in 0...n {
            let t = (turns * Double(i)) / Double(n)
            let phi = t * TAU - Double.pi / 2
            var wob = 0.0
            for k in 0..<5 { wob += amp[k] * sin(Double(k + 1) * phi + ph[k] + drift[k] * t) }
            let out = spacing * grown(t)
            let rad = (r0 + out) * (1 + WOBBLE * wob)
            px[i] = cx + lx0 * out * LEAN + rad * cos(phi)
            py[i] = cy + ly0 * out * LEAN + rad * sin(phi)
            var w = spacing * 0.4 * (0.5 + 0.5 * rate(t + 0.5)) * (0.85 + 0.15 * sin(t * 5.3 + wp))
            w = min(radius * 0.03, max(radius * 0.005, w))
            if w > lw { lw = w }
            pw[i] = w * smooth(t / 0.3) * (0.3 + 0.7 * smooth((turns - t) / 0.2))
        }

        var lx = px, ly = px, rx = px, ry = px
        for i in 0...n {
            let a = max(0, i - 1), b = min(n, i + 1)
            var tx = px[b] - px[a], ty = py[b] - py[a]
            var len = (tx * tx + ty * ty).squareRoot()
            if len == 0 { len = 1 }
            tx /= len
            ty /= len
            let h = pw[i] / 2
            lx[i] = px[i] - ty * h
            ly[i] = py[i] + tx * h
            rx[i] = px[i] + ty * h
            ry[i] = py[i] - tx * h
        }
        return Spiral(n: n, lx: lx, ly: ly, rx: rx, ry: ry, tipX: px[n], tipY: py[n], lw: lw, r0: r0)
    }

    /**
     * Draws the rings and the number around (cx, cy).
     * days may be fractional; number is the count for the heart, or nil for none;
     * core is the share of the radius kept clear for the number; dim shows the number and bud
     * quietly, for a habit not yet done today.
     */
    static func drawRings(_ c: CGContext, cx: CGFloat, cy: CGFloat, radius: CGFloat, seed: Int32, color: RGB,
                          days: Double, number: String?, core: CGFloat = 0.4, dim: Bool = false) {
        let s = spiral(cx: Double(cx), cy: Double(cy), radius: Double(radius), core: Double(core), seed: seed, days: days)

        let path = CGMutablePath()
        path.move(to: CGPoint(x: s.lx[0], y: s.ly[0]))
        for i in 1...s.n { path.addLine(to: CGPoint(x: s.lx[i], y: s.ly[i])) }
        for i in stride(from: s.n, through: 0, by: -1) { path.addLine(to: CGPoint(x: s.rx[i], y: s.ry[i])) }
        path.closeSubpath()

        // heartwood is quieter, the newest wood is brightest
        let quiet = color.cg(0.5)
        let stop = min(0.99, max(0, CGFloat(s.r0) / radius))
        if let gradient = CGGradient(colorsSpace: CGColorSpace(name: CGColorSpace.sRGB),
                                     colors: [quiet, quiet, color.cg()] as CFArray,
                                     locations: [0, stop, 1]) {
            c.saveGState()
            c.addPath(path)
            c.clip()
            let centre = CGPoint(x: cx, y: cy)
            c.drawRadialGradient(gradient, startCenter: centre, startRadius: 0, endCenter: centre, endRadius: radius,
                                 options: [.drawsBeforeStartLocation, .drawsAfterEndLocation])
            c.restoreGState()
        }

        // the bud at the growing tip: open while today is still to do
        let bud = max(CGFloat(s.lw) * 0.9, radius * 0.016)
        let budRect = CGRect(x: CGFloat(s.tipX) - bud, y: CGFloat(s.tipY) - bud, width: bud * 2, height: bud * 2)
        if dim {
            c.setFillColor(Pal.ground.cg())
            c.fillEllipse(in: budRect)
            c.setStrokeColor(color.cg())
            c.setLineWidth(max(1, bud * 0.5))
            c.strokeEllipse(in: budRect)
        } else {
            c.setFillColor(color.cg())
            c.fillEllipse(in: budRect)
        }

        guard let number else { return }
        let r0 = CGFloat(s.r0)
        var size = r0 * 1.12
        var line = textLine(number, size: size, dim: dim)
        let maxW = r0 * 1.5
        let tw = width(line)
        if tw > maxW {
            size *= maxW / tw
            line = textLine(number, size: size, dim: dim)
        }
        drawLine(c, line, x: cx - width(line) / 2, cy: cy)
    }

    /**
     * A whole widget: nothing but the rings and the number. w and h are in points.
     * Normally the number sits at the heart of the rings. On a short, wide strip that would make
     * it too small to read, so there the rings sit beside a larger number.
     */
    static func drawWidget(_ c: CGContext, w: CGFloat, h: CGFloat, seed: Int32, color: RGB, days: Double,
                           number: String?, dim: Bool) {
        let strip = h < 100 && w / h > 1.9
        guard strip, let number else {
            let radius = min(w, h) * 0.5 * 0.9
            drawRings(c, cx: w / 2, cy: h / 2, radius: radius, seed: seed, color: color, days: days,
                      number: number, core: 0.44, dim: dim)
            return
        }
        let radius = h * 0.5 * 0.86
        let line = textLine(number, size: h * 0.56, dim: dim)
        let tw = width(line)
        let gap = h * 0.22
        let x0 = (w - (2 * radius + gap + tw)) / 2
        drawRings(c, cx: x0 + radius, cy: h / 2, radius: radius, seed: seed, color: color, days: days,
                  number: nil, core: 0.2, dim: dim)
        drawLine(c, line, x: x0 + 2 * radius + gap, cy: h / 2)
    }

    // ---------- text ----------

    private static func textLine(_ text: String, size: CGFloat, dim: Bool) -> CTLine {
        let attrs: [NSAttributedString.Key: Any] = [
            NSAttributedString.Key(kCTFontAttributeName as String): NumberFace.font(size),
            NSAttributedString.Key(kCTForegroundColorAttributeName as String): Pal.number.cg(dim ? 0.45 : 1),
        ]
        return CTLineCreateWithAttributedString(NSAttributedString(string: text, attributes: attrs))
    }

    private static func width(_ line: CTLine) -> CGFloat {
        CGFloat(CTLineGetTypographicBounds(line, nil, nil, nil))
    }

    /** Draws a line of text from x so its inked box is centred on cy, in a y-down context. */
    private static func drawLine(_ c: CGContext, _ line: CTLine, x: CGFloat, cy: CGFloat) {
        let ink = CTLineGetBoundsWithOptions(line, .useGlyphPathBounds)
        let asc = ink.maxY, desc = -ink.minY
        let baseline = cy + (asc - desc) / 2
        c.saveGState()
        c.textMatrix = .identity
        c.translateBy(x: x, y: baseline)
        c.scaleBy(x: 1, y: -1)
        c.textPosition = .zero
        CTLineDraw(line, c)
        c.restoreGState()
    }
}
