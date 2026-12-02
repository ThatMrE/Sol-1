package com.thatmre.sol1.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import com.thatmre.sol1.art.Organism
import com.thatmre.sol1.art.Pal
import com.thatmre.sol1.art.Pen
import com.thatmre.sol1.art.SolFontCache
import com.thatmre.sol1.art.fnv
import com.thatmre.sol1.art.ringsFor
import com.thatmre.sol1.art.stageFor
import com.thatmre.sol1.data.Tracker
import com.thatmre.sol1.data.TrackerType
import com.thatmre.sol1.data.stats
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Draws a whole widget into a bitmap. Widgets cannot use custom fonts or free-form shapes, so the
 * organism is drawn here with the same code the app uses and handed to Glance as an image.
 */
object WidgetArt {
    /** Longest side of the bitmap in px, to stay well inside the RemoteViews memory limit. */
    private const val MAX_PX = 720f

    fun render(context: Context, tracker: Tracker, widthDp: Float, heightDp: Float): Bitmap {
        val density = context.resources.displayMetrics.density
        var k = density
        val longest = max(widthDp, heightDp) * k
        if (longest > MAX_PX) k *= MAX_PX / longest
        val wPx = max(1, (widthDp * k).roundToInt())
        val hPx = max(1, (heightDp * k).roundToInt())

        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(k, k)

        val s = tracker.stats()
        val seed = fnv(tracker.id)
        val spec = Organism.WidgetSpec(
            seed = seed,
            color = Pal.speciesFor(seed),
            name = tracker.name,
            number = s.number.toString(),
            unit = s.unit,
            rings = ringsFor(s.days),
            progress = s.milestone.progress,
            stage = stageFor(s.days),
            next = "next ${s.milestone.next} · ${s.milestone.toGo} to go",
            habit = tracker.type == TrackerType.HABIT,
            done = s.doneToday,
            phase = 0f,
            density = 1f,
        )
        Organism.drawWidget(canvas, Pen(SolFontCache.get(context)), widthDp, heightDp, spec)
        return bitmap
    }
}
