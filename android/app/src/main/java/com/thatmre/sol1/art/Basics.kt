package com.thatmre.sol1.art

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.thatmre.sol1.R
import kotlin.math.roundToInt

/** FNV-1a, 32 bit. Same as the site's hash(), so a tracker id picks the same organism everywhere. */
fun fnv(s: String): Int {
    var h = 0x811c9dc5.toInt()
    for (ch in s) {
        h = h xor ch.code
        h *= 0x01000193
    }
    return h
}

/**
 * mulberry32. Same sequence as the site's rng(): for seed 42 the first values are
 * 0.6011037519201636, 0.44829055899754167, 0.8524657934904099.
 */
class Rng(seed: Int) {
    private var a = seed

    fun next(): Double {
        a += 0x6d2b79f5
        var t = (a xor (a ushr 15)) * (1 or a)
        t = (t + ((t xor (t ushr 7)) * (61 or t))) xor t
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0
    }

    /** Next value as a Float in [0, 1). */
    fun f(): Float = next().toFloat()
}

/** The whole palette as ARGB ints, for android.graphics. Compose mirrors these in ui/Theme.kt. */
object Pal {
    const val SOIL = 0xFF0B0E09.toInt()
    const val HUMUS = 0xFF151B0F.toInt()
    const val MOSS = 0xFF4A6B2A.toInt()
    const val BONE = 0xFFEFE9D6.toInt()
    const val MAGENTA = 0xFFFF2D87.toInt()
    const val TAPE = 0xFFF4E9A6.toInt()

    val species: IntArray = intArrayOf(
        0xFFBDFF2E.toInt(), // acid lime
        0xFF2EF2D0.toInt(), // biolume
        0xFFFFB224.toInt(), // amber
        0xFFB07CFF.toInt(), // spore violet
    )

    fun speciesFor(seed: Int): Int = species[seed and 3]

    fun alpha(color: Int, a: Float): Int {
        val v = (a.coerceIn(0f, 1f) * 255f).roundToInt()
        return (color and 0x00FFFFFF) or (v shl 24)
    }
}

/** The four typefaces. display = dripping numerals, body = typewriter, marker = scrawl, heavy = poster caps. */
class SolFonts(
    val display: Typeface,
    val body: Typeface,
    val marker: Typeface,
    val heavy: Typeface,
)

object SolFontCache {
    @Volatile
    private var cached: SolFonts? = null

    fun get(context: Context): SolFonts {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val loaded = load(context.applicationContext)
            cached = loaded
            return loaded
        }
    }

    private fun load(context: Context): SolFonts {
        fun font(id: Int, fallback: Typeface): Typeface =
            try {
                ResourcesCompat.getFont(context, id) ?: fallback
            } catch (e: Exception) {
                fallback
            }
        return SolFonts(
            display = font(R.font.rubik_wet_paint, Typeface.DEFAULT_BOLD),
            body = font(R.font.special_elite, Typeface.MONOSPACE),
            marker = font(R.font.permanent_marker, Typeface.DEFAULT_BOLD),
            heavy = font(R.font.anton, Typeface.DEFAULT_BOLD),
        )
    }
}

/** Growth stages, named for the milestone just reached. */
private val STAGES = listOf(
    0 to "SEED", 1 to "SPORE", 3 to "SPROUT", 7 to "SEEDLING", 14 to "ROOTED", 21 to "TENDRIL",
    30 to "BLOOM", 60 to "THICKET", 90 to "CANOPY", 100 to "GROVE", 180 to "HEARTWOOD",
    200 to "ELDER", 365 to "FOREST", 500 to "WILDLAND", 730 to "ANCIENT", 1000 to "LEGEND",
    1825 to "MYTH", 3650 to "EVERGREEN",
)

fun stageFor(days: Int): String {
    var name = STAGES[0].second
    for ((d, n) in STAGES) if (days >= d) name = n
    return name
}

/** One finished ring per milestone reached. */
fun ringsFor(days: Int): Int = com.thatmre.sol1.data.MILESTONES.count { it <= days }
