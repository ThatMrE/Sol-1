package com.thatmre.sol1.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.thatmre.sol1.art.Pal
import com.thatmre.sol1.art.fnv
import com.thatmre.sol1.data.Repo
import com.thatmre.sol1.data.Tracker
import com.thatmre.sol1.data.TrackerType
import com.thatmre.sol1.data.plural
import com.thatmre.sol1.data.stats
import com.thatmre.sol1.wallpaper.RingsWallpaper
import com.thatmre.sol1.widget.Refresh
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            Sol1Theme { Sol1App() }
        }
        Refresh.scheduleMidnight(this)
    }
}

private val dateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")
private val dateTimeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy HH:mm")

private fun Long.toLocalDateTime(): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()

/**
 * The whole app is a column of trees. Each tracker is its rings and its number; tap one for its
 * name and what you can do with it. The only other thing on screen is a plus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sol1App() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val trackers by Repo.flow(context).collectAsState(initial = emptyList())

    // Rings grow through the day, so a look every half minute is plenty.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }

    var showAdd by remember { mutableStateOf(false) }
    var openId by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Tracker?>(null) }
    var resetting by remember { mutableStateOf<Tracker?>(null) }
    var deleting by remember { mutableStateOf<Tracker?>(null) }

    Scaffold(
        containerColor = Sol.Ground,
        contentColor = Sol.Number,
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            OutlinedIconButton(
                onClick = { showAdd = true },
                modifier = Modifier.size(56.dp),
                border = BorderStroke(1.dp, Sol.Line),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add a tracker", tint = Sol.Number)
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 28.dp,
                end = 28.dp,
                top = padding.calculateTopPadding() + 24.dp,
                bottom = padding.calculateBottomPadding() + 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (trackers.isEmpty()) {
                item {
                    // A bare seed, waiting. Tapping it plants the first tracker.
                    TreeBox(onClick = { showAdd = true }, label = "Add a tracker") {
                        RingsHero(
                            seed = 7,
                            color = Pal.woods[0],
                            days = 0f,
                            number = null,
                            dim = false,
                            description = "No trackers yet",
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            items(trackers, key = { it.id }) { t ->
                val s = t.stats(now)
                val seed = remember(t.id) { fnv(t.id) }
                val waiting = t.type == TrackerType.HABIT && !s.doneToday
                TreeBox(onClick = { openId = t.id }, label = "Open ${t.name}") {
                    RingsHero(
                        seed = seed,
                        color = Pal.woodFor(seed),
                        days = s.growth,
                        number = s.days.toString(),
                        dim = waiting,
                        description = describe(t, s.days, waiting),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    val open = trackers.firstOrNull { it.id == openId }
    if (open != null) {
        ModalBottomSheet(
            onDismissRequest = { openId = null },
            containerColor = Sol.Surface,
            contentColor = Sol.Number,
        ) {
            TrackerSheet(
                tracker = open,
                now = now,
                onCheckIn = {
                    scope.launch {
                        Repo.toggleToday(context, open.id)
                        Refresh.updateWidgets(context)
                    }
                    openId = null
                },
                onReset = { resetting = open; openId = null },
                onEdit = { editing = open; openId = null },
                onWallpaper = {
                    scope.launch { Repo.setWallpaperTracker(context, open.id) }
                    openId = null
                    RingsWallpaper.preview(context)
                },
                onDelete = { deleting = open; openId = null },
            )
        }
    }

    if (showAdd || editing != null) {
        TrackerDialog(
            existing = editing,
            onDismiss = { showAdd = false; editing = null },
            onSave = { t ->
                scope.launch {
                    Repo.upsert(context, t)
                    Refresh.updateWidgets(context)
                }
                showAdd = false
                editing = null
            },
        )
    }

    resetting?.let { t ->
        AlertDialog(
            onDismissRequest = { resetting = null },
            title = { Text("Start again?") },
            text = {
                Text(
                    "${t.name} goes back to zero and grows again from now. " +
                        "Your longest run and total days are kept.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        Repo.slip(context, t.id)
                        Refresh.updateWidgets(context)
                    }
                    resetting = null
                }) { Text("Start again") }
            },
            dismissButton = { TextButton(onClick = { resetting = null }) { Text("Cancel") } },
        )
    }

    deleting?.let { t ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${t.name}?") },
            text = { Text("Its history goes with it. A widget showing it falls back to your first tracker.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        Repo.delete(context, t.id)
                        Refresh.updateWidgets(context)
                    }
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

/** What a screen reader says for a tracker, since the picture itself has no words. */
private fun describe(t: Tracker, days: Int, waiting: Boolean): String {
    val count = plural(days, "day")
    return when {
        t.type == TrackerType.HABIT && waiting -> "${t.name}: $count in a row. Not checked in today."
        t.type == TrackerType.HABIT -> "${t.name}: $count in a row."
        else -> "${t.name}: $count."
    }
}

/** A square for one tree, tappable without a ripple so the screen stays still. */
@Composable
private fun TreeBox(onClick: () -> Unit, label: String, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .widthIn(max = 340.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = label,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** The words for one tracker: its name, where it stands, and what you can do. */
@Composable
private fun TrackerSheet(
    tracker: Tracker,
    now: Long,
    onCheckIn: () -> Unit,
    onReset: () -> Unit,
    onEdit: () -> Unit,
    onWallpaper: () -> Unit,
    onDelete: () -> Unit,
) {
    val s = tracker.stats(now)
    val habit = tracker.type == TrackerType.HABIT
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 28.dp)) {
        Text(tracker.name, style = MaterialTheme.typography.headlineSmall)
        val line = if (habit) {
            "${plural(s.days, "day")} in a row" + if (s.doneToday) " · checked in today" else ""
        } else {
            "${plural(s.days, "day")} · since ${tracker.start.toLocalDateTime().format(dateFmt)}"
        }
        Text(line, style = MaterialTheme.typography.bodyMedium, color = Sol.Quiet, modifier = Modifier.padding(top = 4.dp))
        val more = buildString {
            append("Next ${s.milestone.next} · longest ${s.longest} · total ${s.total}")
            if (!habit) append(" · restarts ${s.resets}")
        }
        Text(more, style = MaterialTheme.typography.bodySmall, color = Sol.Quiet, modifier = Modifier.padding(top = 2.dp))

        Spacer(Modifier.height(20.dp))
        if (habit) {
            if (s.doneToday) {
                OutlinedButton(onClick = onCheckIn, modifier = Modifier.fillMaxWidth()) { Text("Undo today") }
            } else {
                Button(onClick = onCheckIn, modifier = Modifier.fillMaxWidth()) { Text("Check in") }
            }
        } else {
            OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) { Text("Start again") }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onEdit) { Text("Edit") }
            TextButton(onClick = onWallpaper) { Text("Wallpaper") }
            TextButton(onClick = onDelete) { Text("Delete", color = Sol.Quiet) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackerDialog(existing: Tracker?, onDismiss: () -> Unit, onSave: (Tracker) -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: TrackerType.COUNT) }
    var start by remember {
        mutableStateOf(
            if (existing != null && existing.type == TrackerType.COUNT) existing.start.toLocalDateTime()
            else LocalDateTime.now(),
        )
    }
    var showDate by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New tracker" else "Edit tracker") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (existing == null) {
                    Spacer(Modifier.height(12.dp))
                    TypeChoice("Days since", type == TrackerType.COUNT) { type = TrackerType.COUNT }
                    TypeChoice("Daily habit", type == TrackerType.HABIT) { type = TrackerType.HABIT }
                }
                if (type == TrackerType.COUNT) {
                    Spacer(Modifier.height(12.dp))
                    Text("Counting from", style = MaterialTheme.typography.labelMedium, color = Sol.Quiet)
                    OutlinedButton(onClick = { showDate = true }, modifier = Modifier.padding(top = 4.dp)) {
                        Text(start.format(dateTimeFmt))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { start = LocalDateTime.now() }) { Text("Now") }
                        TextButton(onClick = { start = start.with(LocalTime.MIDNIGHT) }) { Text("Midnight that day") }
                    }
                } else {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Check in each day you do it. Miss a day and the count starts again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Sol.Quiet,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val startMs = start.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val t = if (existing != null) {
                        existing.copy(
                            name = name.trim(),
                            start = if (existing.type == TrackerType.COUNT) startMs else existing.start,
                        )
                    } else {
                        Tracker(
                            id = Repo.newId(),
                            name = name.trim(),
                            type = type,
                            start = if (type == TrackerType.COUNT) startMs else 0L,
                        )
                    }
                    onSave(t)
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (showDate) {
        val utcMidnight = start.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = utcMidnight)
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        start = LocalDateTime.of(date, start.toLocalTime())
                    }
                    showDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun TypeChoice(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(label)
    }
}
