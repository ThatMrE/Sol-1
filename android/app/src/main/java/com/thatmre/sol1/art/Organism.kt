package com.thatmre.sol1.art

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * Sol-1 biopunk art, on android.graphics.
 *
 * This is a line-for-line port of assets/organism.js on the site. It uses the same seeded random
 * numbers in the same order, so a tracker looks the same on the site, in the app and on the widget.
 * Keep the two files in step: same call order, same constants.
 */

private val TAU: Float = (PI * 2).toFloat()

class Pt(@JvmField var x: Float, @JvmField var y: Float, @JvmField val nx: Float = 0f, @JvmField val ny: Float = 0f)

/** Paints and scratch objects. Not thread safe: use one Pen per thread. */
class Pen(val fonts: SolFonts) {
    val pFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val pLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    val pText = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val path = Path()
    val bounds = Rect()

    fun fill(color: Int): Paint {
        pFill.shader = null
        pFill.color = color
        return pFill
    }

    fun line(color: Int, width: Float): Paint {
        pLine.pathEffect = null
        pLine.strokeCap = Paint.Cap.BUTT
        pLine.color = color
        pLine.strokeWidth = width
        return pLine
    }

    /** Sets up the text paint: color, size, typeface, centered or left aligned. */
    fun text(color: Int, size: Float, face: android.graphics.Typeface, center: Boolean): Paint {
        pText.shader = null
        pText.color = color
        pText.textSize = size
        pText.typeface = face
        pText.letterSpacing = 0f
        pText.textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
        return pText
    }
}

object Organism {

    private fun deg(rad: Float): Float = (rad * 180f / PI.toFloat())

    // ---------- path helpers ----------

    /** Points evenly spaced along a rounded rectangle, with a normal for each. */
    fun rrectPoints(x: Float, y: Float, w: Float, h: Float, radius: Float, n: Int): List<Pt> {
        val r = min(radius, min(w / 2f, h / 2f))
        val sw = w - 2f * r
        val sh = h - 2f * r
        val arc = (PI.toFloat() * r) / 2f
        val total = 2f * sw + 2f * sh + 4f * arc
        val lens = floatArrayOf(sw, arc, sh, arc, sw, arc, sh, arc)
        val half = PI.toFloat() / 2f

        fun at(seg: Int, t: Float): Pt {
            return when (seg) {
                0 -> Pt(x + r + sw * t, y, 0f, -1f)
                1 -> {
                    val a = -half + t * half
                    Pt(x + w - r + r * cos(a), y + r + r * sin(a), cos(a), sin(a))
                }
                2 -> Pt(x + w, y + r + sh * t, 1f, 0f)
                3 -> {
                    val a = t * half
                    Pt(x + w - r + r * cos(a), y + h - r + r * sin(a), cos(a), sin(a))
                }
                4 -> Pt(x + w - r - sw * t, y + h, 0f, 1f)
                5 -> {
                    val a = half + t * half
                    Pt(x + r + r * cos(a), y + h - r + r * sin(a), cos(a), sin(a))
                }
                6 -> Pt(x, y + h - r - sh * t, -1f, 0f)
                else -> {
                    val a = PI.toFloat() + t * half
                    Pt(x + r + r * cos(a), y + r + r * sin(a), cos(a), sin(a))
                }
            }
        }

        val pts = ArrayList<Pt>(n)
        for (k in 0 until n) {
            var s = ((k + 0.5f) * total) / n
            var seg = 0
            while (seg < 7 && s > lens[seg]) {
                s -= lens[seg]
                seg++
            }
            val t = if (lens[seg] > 0f) min(1f, s / lens[seg]) else 0f
            pts.add(at(seg, t))
        }
        return pts
    }

    /** A wobbly closed ring around (cx, cy). Starts at the top and runs clockwise. */
    fun ringPoints(cx: Float, cy: Float, rx: Float, ry: Float, n: Int, wobble: Float, r: Rng): List<Pt> {
        val pts = ArrayList<Pt>(n)
        for (k in 0 until n) {
            val a = -PI.toFloat() / 2f + (TAU * k) / n
            val f = 1f + wobble * (r.f() * 2f - 1f)
            pts.add(Pt(cx + rx * f * cos(a), cy + ry * f * sin(a)))
        }
        return pts
    }

    /** Closed Catmull-Rom spline through pts, as cubic Bezier segments. */
    fun splinePath(path: Path, pts: List<Pt>) {
        val n = pts.size
        path.moveTo(pts[0].x, pts[0].y)
        for (i in 0 until n) {
            val p0 = pts[(i - 1 + n) % n]
            val p1 = pts[i]
            val p2 = pts[(i + 1) % n]
            val p3 = pts[(i + 2) % n]
            path.cubicTo(
                p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                p2.x, p2.y,
            )
        }
        path.close()
    }

    /** The same spline sampled into a polyline, so a fraction of it can be stroked. */
    fun sampleSpline(pts: List<Pt>, perSeg: Int): List<Pt> {
        val n = pts.size
        val out = ArrayList<Pt>(n * perSeg)
        for (i in 0 until n) {
            val p0 = pts[(i - 1 + n) % n]
            val p1 = pts[i]
            val p2 = pts[(i + 1) % n]
            val p3 = pts[(i + 2) % n]
            val c1x = p1.x + (p2.x - p0.x) / 6f
            val c1y = p1.y + (p2.y - p0.y) / 6f
            val c2x = p2.x - (p3.x - p1.x) / 6f
            val c2y = p2.y - (p3.y - p1.y) / 6f
            for (j in 0 until perSeg) {
                val t = j.toFloat() / perSeg
                val u = 1f - t
                out.add(
                    Pt(
                        u * u * u * p1.x + 3f * u * u * t * c1x + 3f * u * t * t * c2x + t * t * t * p2.x,
                        u * u * u * p1.y + 3f * u * u * t * c1y + 3f * u * t * t * c2y + t * t * t * p2.y,
                    ),
                )
            }
        }
        return out
    }

    fun cardPoints(x: Float, y: Float, w: Float, h: Float, radius: Float, seed: Int, jitter: Float): List<Pt> {
        val r = Rng(seed)
        val perimeter = 2f * (w + h)
        val n = max(12, Math.round(perimeter / 26f))
        val pts = rrectPoints(x, y, w, h, radius, n)
        for (p in pts) {
            val j = jitter * (r.f() * 2f - 1f)
            p.x += p.nx * j
            p.y += p.ny * j
        }
        return pts
    }

    // ---------- small drawing pieces ----------

    fun drawGrain(c: Canvas, pen: Pen, x: Float, y: Float, w: Float, h: Float, seed: Int, count: Int, alpha: Float) {
        val r = Rng(seed)
        val p = pen.pFill
        p.shader = null
        for (i in 0 until count) {
            val px = x + r.f() * w
            val py = y + r.f() * h
            val light = r.f() < 0.5f
            p.color = if (light) Pal.alpha(Pal.BONE, alpha) else Pal.alpha(0xFF000000.toInt(), alpha * 1.6f)
            c.drawRect(px, py, px + 1.2f, py + 1.2f, p)
        }
    }

    /** One mycelium thread: a wandering line that forks. Caller sets the paints' colors and widths. */
    fun hypha(c: Canvas, pen: Pen, r: Rng, x: Float, y: Float, ang: Float, len: Float, depth: Int, tipRadius: Float) {
        val step = 7f
        val n = max(2, floor(len / step).toInt())
        var px = x
        var py = y
        var a = ang
        val forks = ArrayList<FloatArray>()
        val path = pen.path
        path.reset()
        path.moveTo(px, py)
        for (i in 0 until n) {
            a += (r.f() - 0.5f) * 0.55f
            px += cos(a) * step
            py += sin(a) * step
            path.lineTo(px, py)
            if (depth > 0 && r.f() < 0.16f) {
                val sign = if (r.f() < 0.5f) -1f else 1f
                forks.add(floatArrayOf(px, py, a + sign * (0.5f + r.f() * 0.7f), len * 0.55f))
            }
        }
        c.drawPath(path, pen.pLine)
        if (tipRadius > 0f) c.drawCircle(px, py, tipRadius, pen.pFill)
        for (f in forks) hypha(c, pen, r, f[0], f[1], f[2], f[3], depth - 1, tipRadius)
    }

    /** The app background: soil, a faint mycelium net, grain. */
    fun drawSoil(c: Canvas, pen: Pen, w: Float, h: Float, seed: Int) {
        c.drawRect(0f, 0f, w, h, pen.fill(Pal.SOIL))
        val r = Rng(seed)
        pen.line(Pal.alpha(Pal.MOSS, 0.20f), 1f)
        pen.fill(Pal.alpha(Pal.MOSS, 0.30f))
        for (i in 0 until 8) {
            hypha(c, pen, r, r.f() * w, r.f() * h, r.f() * TAU, 90f + r.f() * 140f, 4, 1.6f)
        }
        drawGrain(c, pen, 0f, 0f, w, h, seed + 7, floor(w * h / 240f).toInt(), 0.07f)
    }

    fun drawTape(c: Canvas, pen: Pen, cx: Float, cy: Float, w: Float, h: Float, rot: Float, seed: Int) {
        val r = Rng(seed)
        c.save()
        c.translate(cx, cy)
        c.rotate(deg(rot))
        val path = pen.path
        path.reset()
        val teeth = 5
        val dy = h / teeth
        path.moveTo(-w / 2f, -h / 2f)
        path.lineTo(w / 2f, -h / 2f)
        for (i in 1..teeth) path.lineTo(w / 2f + (if (i % 2 == 0) 0f else 2.5f + r.f()), -h / 2f + dy * i)
        path.lineTo(-w / 2f, h / 2f)
        for (i in teeth - 1 downTo 0) path.lineTo(-w / 2f + (if (i % 2 == 0) 0f else -(2.5f + r.f())), -h / 2f + dy * i)
        path.close()
        c.drawPath(path, pen.fill(Pal.alpha(Pal.TAPE, 0.62f)))
        c.drawPath(path, pen.line(Pal.alpha(0xFF000000.toInt(), 0.18f), 1f))
        c.restore()
    }

    /** Outline of a strip of torn paper: ragged top and bottom, slightly uneven ends. */
    fun tornPoints(x: Float, y: Float, w: Float, h: Float, seed: Int): List<Pt> {
        val r = Rng(seed)
        val nx = max(2, Math.round(w / 9f))
        val pts = ArrayList<Pt>()
        pts.add(Pt(x, y + 2f + r.f() * 2f))
        for (i in 1..nx) pts.add(Pt(x + (w * i) / nx, y + r.f() * 4f))
        pts.add(Pt(x + w - r.f() * 2f, y + h * 0.5f))
        for (i in nx downTo 0) pts.add(Pt(x + (w * i) / nx, y + h - r.f() * 4f))
        pts.add(Pt(x + r.f() * 2f, y + h * 0.5f))
        return pts
    }

    /** A strip of torn xerox paper. Typed text goes on top of it. */
    fun drawPaper(c: Canvas, pen: Pen, x: Float, y: Float, w: Float, h: Float, seed: Int) {
        val pts = tornPoints(x, y, w, h, seed)
        fun trace(ox: Float, oy: Float) {
            val path = pen.path
            path.reset()
            path.moveTo(pts[0].x + ox, pts[0].y + oy)
            for (i in 1 until pts.size) path.lineTo(pts[i].x + ox, pts[i].y + oy)
            path.close()
        }
        trace(2f, 3f)
        c.drawPath(pen.path, pen.fill(Pal.alpha(0xFF000000.toInt(), 0.55f)))
        trace(0f, 0f)
        c.drawPath(pen.path, pen.fill(Pal.BONE))
        drawGrain(c, pen, x, y, w, h, seed + 3, floor(w * h / 120f).toInt(), 0.05f)
    }

    /** Text centered on (0, 0) as the site does: vertical center of the glyph box. */
    private fun drawCenteredText(c: Canvas, pen: Pen, text: String, paint: Paint) {
        paint.getTextBounds(text, 0, text.length, pen.bounds)
        val asc = -pen.bounds.top.toFloat()
        val desc = pen.bounds.bottom.toFloat()
        c.drawText(text, 0f, (asc - desc) / 2f, paint)
    }

    class StickerSize(val w: Float, val h: Float)

    /** A cut-corner sticker with a hard shadow. Returns its width and height. */
    fun drawSticker(
        c: Canvas, pen: Pen, text: String, cx: Float, cy: Float, size: Float, rot: Float,
        bg: Int, fg: Int, face: android.graphics.Typeface, shadow: Int,
    ): StickerSize {
        val tp = pen.text(fg, size, face, true)
        val tw = tp.measureText(text)
        val w = tw + size * 1.2f
        val h = size * 1.55f
        val cut = h * 0.3f
        c.save()
        c.translate(cx, cy)
        c.rotate(deg(rot))
        fun poly(ox: Float, oy: Float) {
            val p = pen.path
            p.reset()
            p.moveTo(-w / 2f + cut + ox, -h / 2f + oy)
            p.lineTo(w / 2f + ox, -h / 2f + oy)
            p.lineTo(w / 2f + ox, h / 2f - cut + oy)
            p.lineTo(w / 2f - cut + ox, h / 2f + oy)
            p.lineTo(-w / 2f + ox, h / 2f + oy)
            p.lineTo(-w / 2f + ox, -h / 2f + cut + oy)
            p.close()
        }
        val d = max(2f, size * 0.2f)
        poly(d, d)
        c.drawPath(pen.path, pen.fill(shadow))
        poly(0f, 0f)
        c.drawPath(pen.path, pen.fill(bg))
        val t2 = pen.text(fg, size, face, true)
        drawCenteredText(c, pen, text, t2)
        c.restore()
        return StickerSize(w, h)
    }

    // ---------- ransom-note lettering ----------

    class RansomItem(
        val ch: String, val face: android.graphics.Typeface, val bi: Int, val sz: Float,
        val rot: Float, val lift: Float, val bw: Float, val x: Float,
    )

    class RansomLayout(val items: List<RansomItem>, val width: Float)

    /** Lays the letters out first so the whole label can be shrunk to fit. */
    fun ransomLayout(pen: Pen, text: String, size: Float, seed: Int): RansomLayout {
        val r = Rng(seed)
        val fams = arrayOf(pen.fonts.heavy, pen.fonts.body, pen.fonts.marker, pen.fonts.heavy)
        val items = ArrayList<RansomItem>()
        var cx = 0f
        val up = text.uppercase()
        for (i in up.indices) {
            val ch = up[i]
            if (ch == ' ') {
                cx += size * 0.35f
                continue
            }
            val fi = floor(r.f() * 4f).toInt().coerceIn(0, 3)
            val bi = floor(r.f() * 4f).toInt().coerceIn(0, 3)
            val sz = size * (0.86f + r.f() * 0.3f)
            val rot = (r.f() - 0.5f) * 0.2f
            val lift = (r.f() - 0.5f) * size * 0.12f
            val tp = pen.text(Pal.BONE, sz, fams[fi], true)
            val s = ch.toString()
            val tw = tp.measureText(s)
            val bw = tw + size * 0.34f
            items.add(RansomItem(s, fams[fi], bi, sz, rot, lift, bw, cx))
            cx += bw + size * 0.05f
        }
        return RansomLayout(items, cx)
    }

    /** Width a ransom label will take at this size, after shrinking to maxW (0 for no limit). */
    fun ransomFit(pen: Pen, text: String, size: Float, seed: Int, maxW: Float): Float {
        val lay = ransomLayout(pen, text, size, seed)
        return if (maxW > 0f && lay.width > maxW) size * maxW / lay.width else size
    }

    fun drawRansom(c: Canvas, pen: Pen, text: String, x: Float, y: Float, sizeIn: Float, seed: Int, maxW: Float): Float {
        var size = sizeIn
        var lay = ransomLayout(pen, text, size, seed)
        if (maxW > 0f && lay.width > maxW) {
            size *= maxW / lay.width
            lay = ransomLayout(pen, text, size, seed)
        }
        val bgs = intArrayOf(Pal.BONE, Pal.speciesFor(seed), Pal.MAGENTA, Pal.SOIL)
        val fgs = intArrayOf(Pal.SOIL, Pal.SOIL, Pal.BONE, Pal.BONE)
        c.save()
        c.translate(x, y)
        for (ri in lay.items) {
            val bh = size * 1.28f
            c.save()
            c.translate(ri.x + ri.bw / 2f, ri.lift)
            c.rotate(deg(ri.rot))
            c.drawRect(-ri.bw / 2f, -bh / 2f, ri.bw / 2f, bh / 2f, pen.fill(bgs[ri.bi]))
            if (ri.bi == 3) {
                val lp = pen.line(Pal.BONE, 1.2f)
                c.drawRect(-ri.bw / 2f, -bh / 2f, ri.bw / 2f, bh / 2f, lp)
            }
            val tp = pen.text(fgs[ri.bi], ri.sz, ri.face, true)
            drawCenteredText(c, pen, ri.ch, tp)
            c.restore()
        }
        c.restore()
        return lay.width
    }

    /** The habit grid: 28 days as spores. */
    fun drawSporeGrid(c: Canvas, pen: Pen, x: Float, y: Float, cell: Float, grid: List<Boolean>, color: Int, seed: Int) {
        val r = Rng(seed)
        val path = pen.path
        for (i in grid.indices) {
            val cx = x + (i % 14) * cell + cell / 2f
            val cy = y + (i / 14) * cell + cell / 2f
            val rad = cell * (0.28f + r.f() * 0.08f)
            val pts = ringPoints(cx, cy, rad, rad, 8, 0.18f, r)
            path.reset()
            splinePath(path, pts)
            if (grid[i]) {
                c.drawPath(path, pen.fill(color))
            } else {
                c.drawPath(path, pen.line(Pal.alpha(Pal.MOSS, 0.9f), 1.2f))
            }
        }
    }

    // ---------- cards ----------

    /**
     * The living card: hard shadow, wobbly body, mycelium inside, bone outline.
     * Draws within (x, y, w, h) plus the shadow offset to the lower right.
     */
    fun drawCardBg(
        c: Canvas, pen: Pen, x: Float, y: Float, w: Float, h: Float, seed: Int, color: Int,
        radius: Float = 26f, jitter: Float = 3.2f, shadow: Float = 6f, border: Float = 2f, hyphae: Int = 6,
    ) {
        val pts = cardPoints(x, y, w, h, radius, seed, jitter)
        val path = Path()
        splinePath(path, pts)

        c.save()
        c.translate(shadow, shadow)
        c.drawPath(path, pen.fill(color))
        c.restore()

        c.drawPath(path, pen.fill(Pal.HUMUS))

        c.save()
        c.clipPath(path)
        val r = Rng(seed + 11)
        pen.line(Pal.alpha(Pal.MOSS, 0.40f), 1f)
        pen.fill(Pal.alpha(Pal.MOSS, 0.55f))
        for (i in 0 until hyphae) {
            hypha(c, pen, r, x + r.f() * w, y + r.f() * h, r.f() * TAU, 70f + r.f() * 110f, 3, 1.5f)
        }
        drawGrain(c, pen, x, y, w, h, seed + 5, floor(w * h / 150f).toInt(), 0.06f)
        c.restore()

        c.drawPath(path, pen.line(Pal.BONE, border))
    }

    // ---------- the organism ----------

    class HeroSpec(
        val seed: Int,
        val color: Int,
        val radius: Float,
        val number: String,
        val unit: String,
        val rings: Int,
        val progress: Float,
        val phase: Float = 0f,
        val detail: Float = 1f,
        val core: Float = 0.44f,
    )

    /** Rings, glow, numeral and spores around (cx, cy). */
    fun drawHero(c: Canvas, pen: Pen, cx: Float, cy: Float, o: HeroSpec) {
        val rad = o.radius
        val seed = o.seed
        val color = o.color
        val breathe = 1f + 0.012f * sin(o.phase * TAU)
        val r0 = rad * o.core
        val shown = min(o.rings, 7)
        val step = (rad - r0) / (shown + 1)
        val lw = max(1.4f, rad * 0.016f)

        // bioluminescent glow
        pen.pFill.shader = RadialGradient(
            cx, cy, rad * 1.05f,
            intArrayOf(Pal.alpha(color, 0.30f), Pal.alpha(color, 0.10f), Pal.alpha(color, 0f)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawCircle(cx, cy, rad * 1.05f, pen.pFill)
        pen.pFill.shader = null

        // mycelium reaching out from the core
        val rm = Rng(seed + 31)
        pen.line(Pal.alpha(Pal.MOSS, 0.75f), max(1f, rad * 0.008f))
        pen.fill(0x00000000)
        val arms = if (o.detail > 0.5f) 9 else 6
        for (k in 0 until arms) {
            val a = (TAU * k) / arms + (rm.f() - 0.5f) * 0.5f
            hypha(c, pen, rm, cx + cos(a) * r0 * 0.9f, cy + sin(a) * r0 * 0.9f, a, rad * (0.75f + rm.f() * 0.35f), 2, 0f)
        }

        // finished rings, oldest inside
        val rr = Rng(seed + 57)
        val path = Path()
        for (i in 0 until shown) {
            val rd = (r0 + (i + 1) * step) * breathe
            val wob = 0.03f + 0.009f * i
            val pts = ringPoints(cx, cy, rd, rd * 0.97f, 26, wob, rr)
            path.reset()
            splinePath(path, pts)
            c.save()
            c.translate(lw * 0.9f, -lw * 0.6f)
            c.drawPath(path, pen.line(Pal.alpha(Pal.MAGENTA, 0.40f), lw * 0.8f))
            c.restore()
            val lp = pen.line(Pal.alpha(color, 0.95f - (0.35f * i) / max(1, shown)), lw * (1.15f - 0.05f * i))
            c.drawPath(path, lp)
        }

        // the ring that is growing now: dotted track, live arc, glowing tip
        val grow = (r0 + (shown + 1) * step) * breathe
        val gp = ringPoints(cx, cy, grow, grow * 0.97f, 26, 0.04f + 0.009f * shown, rr)
        path.reset()
        splinePath(path, gp)
        val track = pen.line(Pal.alpha(Pal.BONE, 0.35f), lw)
        track.pathEffect = DashPathEffect(floatArrayOf(lw * 0.9f, lw * 2.6f), 0f)
        c.drawPath(path, track)
        track.pathEffect = null

        val samples = sampleSpline(gp, 8)
        val upto = max(1, floor(samples.size * o.progress.coerceIn(0.02f, 1f)).toInt())
        path.reset()
        path.moveTo(samples[0].x, samples[0].y)
        var i2 = 1
        while (i2 <= upto && i2 < samples.size) {
            path.lineTo(samples[i2].x, samples[i2].y)
            i2++
        }
        val arc = pen.line(Pal.MAGENTA, lw * 2.1f)
        arc.strokeCap = Paint.Cap.ROUND
        c.drawPath(path, arc)
        arc.strokeCap = Paint.Cap.BUTT
        val tip = samples[min(upto, samples.size - 1)]
        pen.pFill.shader = RadialGradient(
            tip.x, tip.y, lw * 6f,
            intArrayOf(Pal.alpha(Pal.MAGENTA, 0.9f), Pal.alpha(Pal.MAGENTA, 0f)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawCircle(tip.x, tip.y, lw * 6f, pen.pFill)
        pen.pFill.shader = null
        c.drawCircle(tip.x, tip.y, lw * 1.7f, pen.fill(Pal.BONE))

        // spores drifting past the edge
        val rs = Rng(seed + 83)
        val nSpores = Math.round((8 + o.rings * 2) * (0.5f + o.detail * 0.5f))
        for (i in 0 until nSpores) {
            val a = rs.f() * TAU
            val d = grow + step * 0.4f + rs.f() * rad * 0.22f
            val px = cx + cos(a) * d
            val py = cy + sin(a) * d * 0.97f
            val sz = rad * (0.012f + rs.f() * 0.026f)
            val kind = rs.f()
            if (kind < 0.55f) {
                c.drawCircle(px, py, sz, pen.fill(color))
            } else if (kind < 0.8f) {
                c.drawCircle(px, py, sz * 1.5f, pen.line(Pal.BONE, max(1f, sz * 0.5f)))
            } else {
                c.drawCircle(px, py, sz * 0.9f, pen.fill(Pal.MAGENTA))
            }
        }

        // the number
        val text = o.number
        var size = r0 * 1.62f
        var tp = pen.text(Pal.BONE, size, pen.fonts.display, true)
        val maxW = r0 * 1.75f
        val tw = tp.measureText(text)
        if (tw > maxW) {
            size *= maxW / tw
            tp = pen.text(Pal.BONE, size, pen.fonts.display, true)
        }
        tp.getTextBounds(text, 0, text.length, pen.bounds)
        val asc = -pen.bounds.top.toFloat()
        val desc = pen.bounds.bottom.toFloat()
        val base = cy + (asc - desc) / 2f - size * 0.04f
        c.save()
        c.rotate(deg(-0.045f), cx, cy)
        val off = size * 0.045f
        tp.color = Pal.MAGENTA
        c.drawText(text, cx + off, base + off, tp)
        tp.color = Pal.BONE
        c.drawText(text, cx, base, tp)
        c.restore()

        // the unit, typed
        val usize = max(8f, r0 * 0.25f)
        val up = pen.text(Pal.BONE, usize, pen.fonts.body, true)
        up.letterSpacing = 0.18f
        c.drawText(o.unit.uppercase(), cx, cy + r0 * 0.95f, up)
        up.letterSpacing = 0f
    }

    // ---------- the widget ----------

    class WidgetSpec(
        val seed: Int,
        val color: Int,
        val name: String,
        val number: String,
        val unit: String,
        val rings: Int,
        val progress: Float,
        val stage: String,
        val next: String,
        val habit: Boolean,
        val done: Boolean,
        val phase: Float,
        /** Device pixels per dp. */
        val density: Float,
    )

    /** A whole widget in one picture. W and H are device pixels. */
    fun drawWidget(c: Canvas, pen: Pen, w: Float, h: Float, o: WidgetSpec) {
        val dens = o.density
        val wDp = w / dens
        val hDp = h / dens
        val s = dens * min(1.8f, max(0.75f, min(wDp, hDp) / 150f))
        val d = 5f * s
        val cardX = 2f * s
        val cardY = 2f * s
        val cardW = w - d - 4f * s
        val cardH = h - d - 4f * s
        val ratio = wDp / hDp
        val strip = hDp < 95f && ratio > 2.0f
        val wide = !strip && ratio > 1.5f
        val tiny = !strip && !wide && min(wDp, hDp) < 105f

        fun spec(rad: Float) = HeroSpec(
            seed = o.seed, color = o.color, radius = rad, number = o.number, unit = o.unit,
            rings = o.rings, progress = o.progress, phase = o.phase, detail = 0f, core = 0.54f,
        )

        drawCardBg(
            c, pen, cardX, cardY, cardW, cardH, o.seed, o.color,
            radius = 22f * s, jitter = 2.4f * s, shadow = d, border = max(1.5f, 1.6f * s), hyphae = 3,
        )

        if (strip) {
            val size = cardH * 0.66f
            val tp = pen.text(Pal.BONE, size, pen.fonts.display, true)
            val tw = tp.measureText(o.number)
            tp.getTextBounds(o.number, 0, o.number.length, pen.bounds)
            val asc = -pen.bounds.top.toFloat()
            val desc = pen.bounds.bottom.toFloat()
            val nx = cardX + cardH * 0.28f + tw / 2f
            val by = cardY + cardH / 2f + (asc - desc) / 2f - size * 0.03f
            tp.color = Pal.MAGENTA
            c.drawText(o.number, nx + size * 0.04f, by + size * 0.04f, tp)
            tp.color = Pal.BONE
            c.drawText(o.number, nx, by, tp)
            val tx = cardX + cardH * 0.28f + tw + cardH * 0.28f
            val room = cardX + cardW - tx - 8f * s
            drawRansom(c, pen, o.name, tx, cardY + cardH * 0.34f, cardH * 0.24f, o.seed, room)
            val up = pen.text(Pal.alpha(Pal.BONE, 0.85f), cardH * 0.17f, pen.fonts.body, false)
            c.drawText(o.unit.uppercase(), tx, cardY + cardH * 0.74f, up)
            return
        }

        if (wide) {
            drawHero(c, pen, cardX + cardH * 0.52f, cardY + cardH * 0.5f, spec(cardH * 0.45f))
            val tx = cardX + cardH * 1.08f
            val room = cardX + cardW - tx - 8f * s
            drawRansom(c, pen, o.name, tx, cardY + cardH * 0.24f, 13f * s, o.seed, room)
            val sp = pen.text(Pal.BONE, 15f * s, pen.fonts.marker, false)
            c.drawText(o.stage, tx, cardY + cardH * 0.52f, sp)
            if (o.habit && !o.done) {
                val sz = 10f * s
                val sw = pen.text(Pal.SOIL, sz, pen.fonts.heavy, true).measureText("WATER IT") + sz * 1.2f
                drawSticker(
                    c, pen, "WATER IT", tx + sw / 2f, cardY + cardH * 0.76f, sz, -0.05f,
                    Pal.species[1], Pal.SOIL, pen.fonts.heavy, Pal.MAGENTA,
                )
            } else {
                val np = pen.text(Pal.alpha(Pal.BONE, 0.75f), 10f * s, pen.fonts.body, false)
                c.drawText(o.next, tx, cardY + cardH * 0.72f, np)
            }
            return
        }

        if (tiny) {
            drawHero(c, pen, cardX + cardW / 2f, cardY + cardH * 0.5f, spec(min(cardW, cardH) * 0.47f))
            return
        }

        val rad = min(cardW * 0.47f, cardH * 0.41f)
        drawHero(c, pen, cardX + cardW / 2f, cardY + cardH * 0.50f, spec(rad))
        drawRansom(c, pen, o.name, cardX + 10f * s, cardY + 9f * s, 11.5f * s, o.seed, cardW - 28f * s)
        if (o.habit && !o.done) {
            drawSticker(
                c, pen, "WATER IT", cardX + cardW / 2f, cardY + cardH - 15f * s, 11f * s, -0.04f,
                Pal.species[1], Pal.SOIL, pen.fonts.heavy, Pal.MAGENTA,
            )
        } else {
            val mp = pen.text(Pal.BONE, 11f * s, pen.fonts.marker, true)
            c.drawText(o.next, cardX + cardW / 2f, cardY + cardH - 9f * s, mp)
        }
    }
}
