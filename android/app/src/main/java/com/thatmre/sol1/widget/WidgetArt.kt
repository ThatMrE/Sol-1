package com.thatmre.sol1.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import com.thatmre.sol1.art.NumberFace
import com.thatmre.sol1.art.Pal
import com.thatmre.sol1.art.RingKit
import com.thatmre.sol1.art.Rings
import com.thatmre.sol1.art.fnv
import com.thatmre.sol1.data.Tracker
import com.thatmre.sol1.data.TrackerType
import com.thatmre.sol1.data.stats
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Draws a widget into a bitmap: the rings and the number on a clear background. Widgets cannot
 * use a custom typeface or free-form shapes, so the tree is drawn here with the same code the app
 * uses and handed to Glance as an image.
 */
object WidgetArt {
    /** Longest side of the bitmap in px, to stay well inside the RemoteViews memory limit. */
    private const val MAX_PX = 720f

    /** With no tracker yet, draws a bare seed and no number. */
    fun render(context: Context, tracker: Tracker?, widthDp: Float, heightDp: Float): Bitmap {
        var k = context.resources.displayMetrics.density
        val longest = max(widthDp, heightDp) * k
        if (longest > MAX_PX) k *= MAX_PX / longest
        val wPx = max(1, (widthDp * k).roundToInt())
        val hPx = max(1, (heightDp * k).roundToInt())

        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(k, k)
        val kit = RingKit(NumberFace.get(context))

        if (tracker == null) {
            Rings.drawWidget(canvas, kit, widthDp, heightDp, 7, Pal.woods[0], 0f, null, false)
            return bitmap
        }
        val s = tracker.stats()
        val seed = fnv(tracker.id)
        val waiting = tracker.type == TrackerType.HABIT && !s.doneToday
        Rings.drawWidget(canvas, kit, widthDp, heightDp, seed, Pal.woodFor(seed), s.growth, s.days.toString(), waiting)
        return bitmap
    }
}
