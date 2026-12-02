package com.thatmre.sol1.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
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
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.thatmre.sol1.art.stageFor
import com.thatmre.sol1.data.Repo
import com.thatmre.sol1.data.Tracker
import com.thatmre.sol1.data.TrackerType
import com.thatmre.sol1.data.stats
import com.thatmre.sol1.ui.MainActivity

val TrackerIdKey = ActionParameters.Key<String>("trackerId")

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

    if (tracker == null) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color(0xFF0B0E09)))
                .cornerRadius(20.dp)
                .clickable(actionStartActivity<MainActivity>())
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "PLANT A TRACKER IN SOL-1",
                style = TextStyle(
                    color = ColorProvider(Color(0xFFEFE9D6)),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
            )
        }
        return
    }

    val s = tracker.stats()
    val bitmap = remember(tracker, size) {
        WidgetArt.render(context, tracker, size.width.value, size.height.value)
    }
    val description = "${tracker.name}: ${s.number} ${s.unit}. Stage ${stageFor(s.days).lowercase()}. " +
        "Next milestone ${s.milestone.next} days."

    val canCheckIn = tracker.type == TrackerType.HABIT && !s.doneToday && size.height.value >= 105f

    // One root, children stacked: the picture opens the app, and on habit widgets a transparent
    // strip over the drawn sticker is a real button.
    Box(modifier = GlanceModifier.fillMaxSize()) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .clickable(actionStartActivity<MainActivity>()),
        ) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = description,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        }
        if (canCheckIn) {
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(size.height * 0.30f)
                        .clickable(actionRunCallback<CheckInAction>(actionParametersOf(TrackerIdKey to tracker.id))),
                ) {}
            }
        }
    }
}

/** Widget sticker: mark today's habit done and refresh every widget. */
class CheckInAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[TrackerIdKey] ?: return
        Repo.checkInToday(context, id)
        Sol1Widget().updateAll(context)
    }
}
