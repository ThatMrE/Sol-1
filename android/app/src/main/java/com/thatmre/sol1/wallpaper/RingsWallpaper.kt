package com.thatmre.sol1.wallpaper

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.thatmre.sol1.art.NumberFace
import com.thatmre.sol1.art.Pal
import com.thatmre.sol1.art.RingKit
import com.thatmre.sol1.art.Rings
import com.thatmre.sol1.art.fnv
import com.thatmre.sol1.data.Repo
import com.thatmre.sol1.data.Tracker
import com.thatmre.sol1.data.TrackerType
import com.thatmre.sol1.data.stats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * The live wallpaper: one tree on the ground colour, the same picture as the app and the widget,
 * sitting a little below the middle of the screen so the clock stays clear.
 *
 * It only works while it is on screen. Then it redraws when the trackers change and once a
 * minute, so a count's rings keep growing through the day and a habit rolls over at midnight.
 */
class RingsWallpaper : WallpaperService() {
    override fun onCreateEngine(): Engine = RingsEngine()

    private inner class RingsEngine : Engine() {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private var job: Job? = null
        private var tracker: Tracker? = null
        private var kit: RingKit? = null

        override fun onVisibilityChanged(visible: Boolean) {
            job?.cancel()
            job = null
            if (!visible) return
            job = scope.launch {
                launch {
                    Repo.wallpaperFlow(applicationContext).collect { t ->
                        val changed = t?.id != tracker?.id
                        tracker = t
                        if (changed) notifyColorsChanged()
                        draw()
                    }
                }
                while (isActive) {
                    delay(60_000)
                    draw()
                }
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            draw()
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            draw()
        }

        override fun onDestroy() {
            scope.cancel()
            super.onDestroy()
        }

        /** The ground and the tree's wood, so the system's colours follow the tree. */
        override fun onComputeColors(): WallpaperColors {
            val t = tracker
            val wood = if (t == null) Pal.woods[0] else Pal.woodFor(fnv(t.id))
            return WallpaperColors(Color.valueOf(wood), Color.valueOf(Pal.GROUND), null)
        }

        private fun draw() {
            val holder = surfaceHolder ?: return
            val canvas = try {
                holder.lockCanvas()
            } catch (e: Exception) {
                null
            } ?: return
            try {
                paint(canvas)
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
        }

        private fun paint(c: Canvas) {
            val w = c.width.toFloat()
            val h = c.height.toFloat()
            c.drawColor(Pal.GROUND)
            val k = kit ?: RingKit(NumberFace.get(applicationContext)).also { kit = it }
            val radius = min(w, h) * 0.5f * 0.78f
            val cx = w / 2f
            val cy = h * 0.56f
            val t = tracker
            if (t == null) {
                // a bare seed, waiting
                Rings.drawRings(c, k, cx, cy, radius, 7, Pal.woods[0], 0f, null)
                return
            }
            val s = t.stats()
            val seed = fnv(t.id)
            val waiting = t.type == TrackerType.HABIT && !s.doneToday
            Rings.drawRings(c, k, cx, cy, radius, seed, Pal.woodFor(seed), s.growth, s.days.toString(), dim = waiting)
        }
    }

    companion object {
        /**
         * Shows the system's preview of this wallpaper, where it can be set for the home screen,
         * the lock screen or both. If Sol-1 is already the wallpaper, there is nothing to show:
         * it has already picked up the new tracker.
         */
        fun preview(context: Context) {
            val component = ComponentName(context, RingsWallpaper::class.java)
            if (WallpaperManager.getInstance(context).wallpaperInfo?.component == component) return
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
            try {
                context.startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                try {
                    context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
                } catch (_: ActivityNotFoundException) {
                }
            }
        }
    }
}
