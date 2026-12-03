package com.thatmre.sol1.art

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.thatmre.sol1.R
import kotlin.math.roundToInt

/** FNV-1a, 32 bit. Same as the site's hash(), so a tracker id grows the same tree everywhere. */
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
}

/** The palette as ARGB ints, for android.graphics. Compose mirrors these in ui/Theme.kt. */
object Pal {
    const val GROUND = 0xFF0D0F0B.toInt()
    const val NUMBER = 0xFFEDE6D6.toInt()

    /** Birch, oak, moss, cedar. */
    val woods: IntArray = intArrayOf(
        0xFFD8CDB4.toInt(),
        0xFFC9A26B.toInt(),
        0xFF9DB07A.toInt(),
        0xFFC4876A.toInt(),
    )

    fun woodFor(seed: Int): Int = woods[seed and 3]

    fun alpha(color: Int, a: Float): Int {
        val v = (a.coerceIn(0f, 1f) * 255f).roundToInt()
        return (color and 0x00FFFFFF) or (v shl 24)
    }
}

/** The one typeface: Fraunces Light, for the number. */
object NumberFace {
    @Volatile
    private var cached: Typeface? = null

    fun get(context: Context): Typeface {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val loaded = try {
                ResourcesCompat.getFont(context.applicationContext, R.font.fraunces_light) ?: Typeface.SERIF
            } catch (e: Exception) {
                Typeface.SERIF
            }
            cached = loaded
            return loaded
        }
    }
}
