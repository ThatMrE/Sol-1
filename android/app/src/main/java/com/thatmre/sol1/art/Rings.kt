package com.thatmre.sol1.art

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Sol-1 tree rings, on android.graphics.
 *
 * The whole picture is one thing: a single spiral of growth rings with the day count at its heart.
 * The spiral gets longer every day. For the first month the trunk grows outward; after that the
 * rings pack closer, the way a tree's do. Each tracker id seeds its own slightly irregular shape.
 *
 * This is a line-for-line port of assets/rings.js on the site. It uses the same seeded random
 * numbers in the same order, so a tracker looks the same on the site, in the app and on the widget.
 * Keep the two in step: same call order, same constants.
 */

/** Paints and scratch objects for drawing rings. Not thread safe: use one per thread. */
class RingKit(val face: Typeface) {
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val path = Path()
    val bounds = Rect()
}

object Rings {
    private const val TAU = PI * 2
    private const val MAX_TURNS = 30.0

    /** Turns of the spiral that fit before the rings start packing closer. */
    private const val OPEN_TURNS = 6.0
    private const val PER_TURN = 72

    /** How lumpy the outline is, and how far the heart sits off centre, as shares of the radius. */
    private const val WOBBLE = 0.075
    private const val LEAN = 0.14

    /** How many times the spiral has wound after this many days. Days may be fractional. */
    fun turnsFor(days: Double): Double = min(MAX_TURNS, 0.75 + 1.1 * max(0.0, days).pow(0.43))

    private fun smooth(x: Double): Double {
        val t = min(1.0, max(0.0, x))
        return t * t * (3 - 2 * t)
    }

    class Spiral(
        val n: Int,
        val lx: FloatArray,
        val ly: FloatArray,
        val rx: FloatArray,
        val ry: FloatArray,
        val tipX: Float,
        val tipY: Float,
        val lw: Float,
        val r0: Float,
    )

    /**
     * The spiral as a ribbon: two edges of points, plus where its growing tip is.
     * radius is the outer radius available, core is the share of it kept clear for the number.
     *
     * Three things keep it from looking drawn with a compass, all seeded by the tracker:
     * the outline is lumpy and the lumps carry from one ring to the next; good and lean years
     * make the rings wider and narrower; and the rings lean to one side, away from the heart.
     */
    fun spiral(cx: Double, cy: Double, radius: Double, core: Double, seed: Int, days: Double): Spiral {
        val r = Rng(seed)
        val amp = DoubleArray(5)
        val ph = DoubleArray(5)
        val drift = DoubleArray(5)
        var sum = 0.0
        for (k in 1..5) {
            val a = (0.5 + r.next()) / k
            amp[k - 1] = a
            sum += a
            ph[k - 1] = r.next() * TAU
            drift[k - 1] = (r.next() - 0.5) * 0.5
        }
        for (k in 0 until 5) amp[k] /= sum
        val g1 = r.next() * TAU
        val g2 = r.next() * TAU
        val lean = r.next() * TAU
        val wp = r.next() * TAU

        // growth rate through the years, and its running total (the integral of rate)
        val a1 = 0.5
        val f1 = 1.9
        val a2 = 0.3
        val f2 = 0.7
        fun rate(t: Double): Double = 1 + a1 * sin(f1 * t + g1) + a2 * sin(f2 * t + g2)
        fun grown(t: Double): Double =
            t + (a1 * (cos(g1) - cos(f1 * t + g1))) / f1 + (a2 * (cos(g2) - cos(f2 * t + g2))) / f2

        val turns = turnsFor(days)
        val r0 = radius * core
        val band = ((radius * 0.97) / (1 + WOBBLE) - r0) / (1 + LEAN)
        val spacing = band / max(OPEN_TURNS, grown(turns))
        val n = max(8, ceil(turns * PER_TURN).toInt())
        val lx0 = cos(lean)
        val ly0 = sin(lean)

        val px = DoubleArray(n + 1)
        val py = DoubleArray(n + 1)
        val pw = DoubleArray(n + 1)
        var lw = 0.0
        for (i in 0..n) {
            val t = (turns * i) / n
            val phi = t * TAU - PI / 2
            var wob = 0.0
            for (k in 0 until 5) wob += amp[k] * sin((k + 1) * phi + ph[k] + drift[k] * t)
            val out = spacing * grown(t)
            val rad = (r0 + out) * (1 + WOBBLE * wob)
            px[i] = cx + lx0 * out * LEAN + rad * cos(phi)
            py[i] = cy + ly0 * out * LEAN + rad * sin(phi)
            var w = spacing * 0.4 * (0.5 + 0.5 * rate(t + 0.5)) * (0.85 + 0.15 * sin(t * 5.3 + wp))
            w = min(radius * 0.03, max(radius * 0.005, w))
            if (w > lw) lw = w
            pw[i] = w * smooth(t / 0.3) * (0.3 + 0.7 * smooth((turns - t) / 0.2))
        }

        val lx = FloatArray(n + 1)
        val ly = FloatArray(n + 1)
        val rx = FloatArray(n + 1)
        val ry = FloatArray(n + 1)
        for (i in 0..n) {
            val a = max(0, i - 1)
            val b = min(n, i + 1)
            var tx = px[b] - px[a]
            var ty = py[b] - py[a]
            val len = sqrt(tx * tx + ty * ty).let { if (it == 0.0) 1.0 else it }
            tx /= len
            ty /= len
            val h = pw[i] / 2
            lx[i] = (px[i] - ty * h).toFloat()
            ly[i] = (py[i] + tx * h).toFloat()
            rx[i] = (px[i] + ty * h).toFloat()
            ry[i] = (py[i] - tx * h).toFloat()
        }
        return Spiral(n, lx, ly, rx, ry, px[n].toFloat(), py[n].toFloat(), lw.toFloat(), r0.toFloat())
    }

    /**
     * Draws the rings and the number around (cx, cy).
     *
     * @param days age in days, may be fractional
     * @param number the count to show at the heart, or null for none
     * @param core share of the radius kept clear for the number
     * @param dim show the number and bud quietly, for a habit not yet done today
     */
    fun drawRings(
        c: Canvas, kit: RingKit, cx: Float, cy: Float, radius: Float,
        seed: Int, color: Int, days: Float, number: String?, core: Float = 0.4f, dim: Boolean = false,
    ) {
        val s = spiral(cx.toDouble(), cy.toDouble(), radius.toDouble(), core.toDouble(), seed, days.toDouble())

        val path = kit.path
        path.reset()
        path.moveTo(s.lx[0], s.ly[0])
        for (i in 1..s.n) path.lineTo(s.lx[i], s.ly[i])
        for (i in s.n downTo 0) path.lineTo(s.rx[i], s.ry[i])
        path.close()
        // heartwood is quieter, the newest wood is brightest
        val quiet = Pal.alpha(color, 0.5f)
        kit.fill.shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(quiet, quiet, color),
            floatArrayOf(0f, (s.r0 / radius).coerceIn(0f, 0.99f), 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawPath(path, kit.fill)
        kit.fill.shader = null

        // the bud at the growing tip: open while today is still to do
        val bud = max(s.lw * 0.9f, radius * 0.016f)
        if (dim) {
            kit.fill.color = Pal.GROUND
            c.drawCircle(s.tipX, s.tipY, bud, kit.fill)
            kit.line.color = color
            kit.line.strokeWidth = max(1f, bud * 0.5f)
            c.drawCircle(s.tipX, s.tipY, bud, kit.line)
        } else {
            kit.fill.color = color
            c.drawCircle(s.tipX, s.tipY, bud, kit.fill)
        }

        if (number == null) return
        val tp = kit.text
        tp.typeface = kit.face
        tp.textAlign = Paint.Align.CENTER
        var size = s.r0 * 1.12f
        tp.textSize = size
        val maxW = s.r0 * 1.5f
        val tw = tp.measureText(number)
        if (tw > maxW) {
            size *= maxW / tw
            tp.textSize = size
        }
        tp.color = Pal.alpha(Pal.NUMBER, if (dim) 0.45f else 1f)
        drawTextCentred(c, kit, number, cx, cy)
    }

    /** Draws text so its inked box is centred on cy. Uses the text paint as already set up. */
    private fun drawTextCentred(c: Canvas, kit: RingKit, text: String, x: Float, cy: Float) {
        kit.text.getTextBounds(text, 0, text.length, kit.bounds)
        val asc = -kit.bounds.top.toFloat()
        val desc = kit.bounds.bottom.toFloat()
        c.drawText(text, x, cy + (asc - desc) / 2f, kit.text)
    }

    /**
     * A whole widget: nothing but the rings and the number. w and h are in dp.
     * Normally the number sits at the heart of the rings. On a short, wide strip that would make
     * it too small to read, so there the rings sit beside a larger number.
     */
    fun drawWidget(
        c: Canvas, kit: RingKit, w: Float, h: Float,
        seed: Int, color: Int, days: Float, number: String?, dim: Boolean,
    ) {
        val strip = h < 100f && w / h > 1.9f
        if (!strip || number == null) {
            val radius = min(w, h) * 0.5f * 0.9f
            drawRings(c, kit, w / 2f, h / 2f, radius, seed, color, days, number, core = 0.44f, dim = dim)
            return
        }
        val radius = h * 0.5f * 0.86f
        val size = h * 0.56f
        val tp = kit.text
        tp.typeface = kit.face
        tp.textSize = size
        val tw = tp.measureText(number)
        val gap = h * 0.22f
        val x0 = (w - (2f * radius + gap + tw)) / 2f
        drawRings(c, kit, x0 + radius, h / 2f, radius, seed, color, days, null, core = 0.2f, dim = dim)
        tp.typeface = kit.face
        tp.textSize = size
        tp.textAlign = Paint.Align.LEFT
        tp.color = Pal.alpha(Pal.NUMBER, if (dim) 0.45f else 1f)
        drawTextCentred(c, kit, number, x0 + 2f * radius + gap, h / 2f)
    }
}
