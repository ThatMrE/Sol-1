package com.thatmre.sol1.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import com.thatmre.sol1.art.Pal
import com.thatmre.sol1.art.fnv
import com.thatmre.sol1.data.Repo
import com.thatmre.sol1.data.Tracker
import com.thatmre.sol1.data.stats
import com.thatmre.sol1.ui.RingsHero
import com.thatmre.sol1.ui.Sol
import com.thatmre.sol1.ui.Sol1Theme
import kotlinx.coroutines.launch

/** Shown when a widget is added (optional) or reconfigured: pick which tracker it displays. */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_CANCELED)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setContent {
            Sol1Theme {
                TrackerPicker("Show on this widget") { trackerId ->
                    lifecycleScope.launch {
                        Repo.bindWidget(this@WidgetConfigActivity, appWidgetId, trackerId)
                        val glanceId = GlanceAppWidgetManager(this@WidgetConfigActivity).getGlanceIdBy(appWidgetId)
                        Sol1Widget().update(this@WidgetConfigActivity, glanceId)
                        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
                        finish()
                    }
                }
            }
        }
    }
}

/**
 * Pick a tracker, for a widget or the wallpaper. Here the trackers need their names, so each row
 * is a small tree beside its name.
 */
@Composable
internal fun TrackerPicker(title: String, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val trackers by Repo.flow(context).collectAsState(initial = emptyList())
    Scaffold(containerColor = Sol.Ground, contentColor = Sol.Number) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 24.dp,
                end = 24.dp,
                top = padding.calculateTopPadding() + 24.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    if (trackers.isEmpty()) "Add a tracker in Sol-1 first" else title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Sol.Quiet,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            items(trackers, key = { it.id }) { t -> PickRow(t, onPick) }
        }
    }
}

@Composable
private fun PickRow(t: Tracker, onPick: (String) -> Unit) {
    val s = t.stats()
    val seed = remember(t.id) { fnv(t.id) }
    Row(
        Modifier.fillMaxWidth().clickable { onPick(t.id) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        RingsHero(
            seed = seed,
            color = Pal.woodFor(seed),
            days = s.growth,
            number = s.days.toString(),
            dim = false,
            description = "${s.days} days",
            modifier = Modifier.size(84.dp),
        )
        Text(t.name, style = MaterialTheme.typography.titleLarge)
    }
}
