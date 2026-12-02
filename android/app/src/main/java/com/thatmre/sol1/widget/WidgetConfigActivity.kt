package com.thatmre.sol1.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import com.thatmre.sol1.art.Pal
import com.thatmre.sol1.art.fnv
import com.thatmre.sol1.data.Repo
import com.thatmre.sol1.data.Tracker
import com.thatmre.sol1.data.stats
import com.thatmre.sol1.ui.AntonFamily
import com.thatmre.sol1.ui.EliteFamily
import com.thatmre.sol1.ui.MarkerFamily
import com.thatmre.sol1.ui.PaperText
import com.thatmre.sol1.ui.RansomLabel
import com.thatmre.sol1.ui.Sol
import com.thatmre.sol1.ui.Sol1Theme
import com.thatmre.sol1.ui.hardShadow
import com.thatmre.sol1.ui.rememberPen
import com.thatmre.sol1.ui.soilBackground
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
                ConfigScreen { trackerId ->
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

@Composable
private fun ConfigScreen(onPick: (String) -> Unit) {
    val context = LocalContext.current
    val pen = rememberPen()
    val trackers by Repo.flow(context).collectAsState(initial = emptyList())
    Box(Modifier.fillMaxSize().soilBackground(pen, 9)) {
        Scaffold(containerColor = Color.Transparent, contentColor = Sol.Bone) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 16.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    Column {
                        Text("SHOW ON THIS WIDGET", color = Sol.Bone, fontFamily = AntonFamily, fontSize = 30.sp, letterSpacing = 1.sp)
                        Text(
                            "pick one. long-press the widget later to change it.",
                            color = Sol.Magenta,
                            fontFamily = MarkerFamily,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(top = 4.dp).rotate(-1f),
                        )
                    }
                }
                if (trackers.isEmpty()) {
                    item {
                        Text(
                            "NOTHING'S GROWING YET. OPEN SOL-1 AND PLANT A TRACKER FIRST.",
                            color = Sol.BoneDim,
                            fontFamily = EliteFamily,
                            fontSize = 13.sp,
                        )
                    }
                }
                items(trackers, key = { it.id }) { t -> PickCard(t, onPick) }
            }
        }
    }
}

@Composable
private fun PickCard(t: Tracker, onPick: (String) -> Unit) {
    val s = t.stats()
    val seed = remember(t.id) { fnv(t.id) }
    val tint = Color(Pal.speciesFor(seed))
    val shape = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp)
    Box(Modifier.fillMaxWidth().padding(end = 8.dp, bottom = 8.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .hardShadow(shape, tint, 6.dp, 6.dp)
                .clip(shape)
                .background(Sol.Bone)
                .clickable { onPick(t.id) }
                .padding(16.dp),
        ) {
            RansomLabel(t.name, seed, 20.dp, maxWidth = 260.dp, tilt = -1.5f)
            Text("${s.number} ${s.unit}".uppercase(), style = PaperText, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
