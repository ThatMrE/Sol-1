package com.thatmre.sol1.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.unit.ColorProvider
import com.thatmre.sol1.data.Repo
import com.thatmre.sol1.data.Tracker
import com.thatmre.sol1.data.TrackerType
import com.thatmre.sol1.data.plural
import com.thatmre.sol1.data.stats
import com.thatmre.sol1.ui.MainActivity

val TrackerIdKey = ActionParameters.Key<String>("trackerId")

/**
 * The widget shows the rings and the number, nothing else.
 *
 * A habit that still needs today's check-in shows its number quietly and its bud open; tapping
 * the widget checks it in. Any other tap opens the app.
 */
class Sol1Widget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val tracker = Repo.trackerForWidget(context, appWidgetId)
        provideContent {
            WidgetContent(context, tracker)
        }
    }
}

@Composable
private fun WidgetContent(context: Context, tracker: Tracker?) {
    val size = LocalSize.current
    val stats = tracker?.stats()
    val waiting = tracker != null && stats != null && tracker.type == TrackerType.HABIT && !stats.doneToday

    val bitmap = remember(tracker, size, stats?.days, waiting) {
        WidgetArt.render(context, tracker, size.width.value, size.height.value)
    }
    val description = when {
        tracker == null || stats == null -> "Sol-1. No tracker yet."
        waiting -> "${tracker.name}: ${plural(stats.days, "day")} in a row. Tap to check in today."
        else -> "${tracker.name}: ${plural(stats.days, "day")}."
    }
    val onTap: Action = if (tracker != null && waiting) {
        actionRunCallback<CheckInAction>(actionParametersOf(TrackerIdKey to tracker.id))
    } else {
        actionStartActivity<MainActivity>()
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF0D0F0B)))
            .cornerRadius(28.dp)
            .clickable(onTap),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = description,
            modifier = GlanceModifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}

/** A tap on a waiting habit widget: mark today done and refresh every widget. */
class CheckInAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[TrackerIdKey] ?: return
        Repo.checkInToday(context, id)
        Sol1Widget().updateAll(context)
    }
}
