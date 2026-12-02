package com.thatmre.sol1.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thatmre.sol1.art.Pal
import com.thatmre.sol1.art.fnv
import com.thatmre.sol1.art.ringsFor
import com.thatmre.sol1.art.stageFor
import com.thatmre.sol1.data.Tracker
import com.thatmre.sol1.data.TrackerType
import com.thatmre.sol1.data.plural
import com.thatmre.sol1.data.stats
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())

/** One tracker as a living thing: rings that grow with the count, a typed ledger, sticker buttons. */
@Composable
fun TrackerCard(
    tracker: Tracker,
    now: Long,
    onCheckIn: () -> Unit,
    onSlip: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val pen = rememberPen()
    val s = tracker.stats(now)
    val seed = remember(tracker.id) { fnv(tracker.id) }
    val color = remember(seed) { Pal.speciesFor(seed) }
    val tint = Color(color)
    val habit = tracker.type == TrackerType.HABIT

    Box(Modifier.fillMaxWidth().padding(end = 8.dp, bottom = 8.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .organicCard(pen, seed, color)
                .padding(start = 18.dp, end = 12.dp, top = 22.dp, bottom = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BoxWithConstraints(Modifier.weight(1f)) {
                    RansomLabel(tracker.name, seed, 22.dp, maxWidth = maxWidth - 8.dp)
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit ${tracker.name}", tint = Sol.Bone)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete ${tracker.name}", tint = Sol.Bone)
                }
            }

            Box(Modifier.fillMaxWidth().padding(end = 6.dp)) {
                OrganismHero(
                    seed = seed,
                    color = color,
                    number = s.number.toString(),
                    unit = s.unit,
                    rings = ringsFor(s.days),
                    progress = s.milestone.progress,
                    description = "${tracker.name}: ${s.number} ${s.unit}. Stage ${stageFor(s.days).lowercase()}.",
                    modifier = Modifier.fillMaxWidth().aspectRatio(1.12f),
                )
                StageTag(stageFor(s.days), Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 10.dp))
            }

            Spacer(Modifier.height(6.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp)
                    .paperBackground(pen, seed + 1)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (habit) {
                    Text(if (s.doneToday) "CHECKED IN TODAY ✓" else "NOT CHECKED IN YET TODAY", style = PaperText)
                } else {
                    val mm = "%02d".format(s.mins)
                    val ss = "%02d".format(s.secs)
                    Text("${s.days} DAYS ${s.hours}H ${mm}M ${ss}S", style = PaperText)
                    val since = Instant.ofEpochMilli(tracker.start).atZone(ZoneId.systemDefault()).format(dateFmt)
                    Text("SINCE ${since.uppercase()}", style = PaperText)
                }
                Text("NEXT: ${s.milestone.next} DAYS · ${s.milestone.toGo} TO GO", style = PaperText)
                val tail = if (habit) "LONGEST ${s.longest} · TOTAL ${s.total}" else "LONGEST ${s.longest} · TOTAL ${s.total} · SLIPS ${s.resets}"
                Text(tail, style = PaperText)
            }

            if (habit) {
                BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                    SporeGrid(s.grid, seed, color, cell = (maxWidth - 6.dp) / 14)
                }
            }

            Spacer(Modifier.height(16.dp))
            if (habit) {
                if (s.doneToday) {
                    Sticker("UNDO TODAY", onCheckIn, background = Sol.Bone, shadow = tint, tilt = -2f)
                } else {
                    Sticker("WATER IT", onCheckIn, background = Sol.Biolume, shadow = Sol.Magenta, tilt = -2f)
                }
            } else {
                Sticker("I SLIPPED", onSlip, background = Sol.Magenta, foreground = Sol.Bone, shadow = Sol.Bone, tilt = -2f)
            }
        }
    }
}

/** Shown when nothing is growing yet. */
@Composable
fun EmptyPatch() {
    val pen = rememberPen()
    Column(
        Modifier
            .fillMaxWidth()
            .padding(end = 6.dp)
            .paperBackground(pen, 77)
            .padding(horizontal = 18.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("NOTHING'S GROWING YET.", color = Sol.Soil, fontFamily = AntonFamily, fontSize = 24.sp)
        Text(
            "Plant a “days since” counter for sobriety, or a daily habit you want to keep alive. Day one is the hardest and the most important.",
            style = PaperText,
        )
    }
}

/** How to get the widget onto the lock screen. */
@Composable
fun HowTo() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, end = 8.dp)
            .dashedBox(Sol.Moss)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("PUT IT ON THE LOCK SCREEN", color = Sol.Magenta, fontFamily = MarkerFamily, fontSize = 18.sp)
        Text(
            "Settings, Display & touch, Lock screen, then turn on Widgets on lock screen. " +
                "Swipe to the widget page on the lock screen, tap Add, and pick Sol-1. " +
                "Long-press the widget to change which tracker it shows. " +
                "It works on the home screen too.",
            color = Sol.BoneDim,
            fontFamily = EliteFamily,
            fontSize = 12.sp,
        )
    }
}

/** Plural helper re-exported for the dialogs. */
fun daysLabel(n: Int): String = plural(n, "day")
