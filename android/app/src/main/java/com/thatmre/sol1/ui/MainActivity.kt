package com.thatmre.sol1.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thatmre.sol1.data.Repo
import com.thatmre.sol1.data.Tracker
import com.thatmre.sol1.data.TrackerType
import com.thatmre.sol1.data.plural
import com.thatmre.sol1.data.stats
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

private val dateTimeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy HH:mm")

private fun Long.toLocalDateTime(): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()

@Composable
fun Sol1App() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pen = rememberPen()
    val trackers by Repo.flow(context).collectAsState(initial = emptyList())

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Tracker?>(null) }
    var slipping by remember { mutableStateOf<Tracker?>(null) }
    var deleting by remember { mutableStateOf<Tracker?>(null) }

    Box(Modifier.fillMaxSize().soilBackground(pen)) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = Sol.Bone,
            floatingActionButton = {
                Sticker(
                    text = "+ PLANT DAY ONE",
                    onClick = { showAdd = true },
                    background = Sol.Lime,
                    shadow = Sol.Magenta,
                    tilt = -3f,
                    fontSize = 20,
                    modifier = Modifier.padding(end = 6.dp, bottom = 6.dp),
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 12.dp,
                    top = padding.calculateTopPadding() + 12.dp,
                    bottom = padding.calculateBottomPadding() + 120.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                item { Masthead() }
                if (trackers.isEmpty()) {
                    item { EmptyPatch() }
                }
                items(trackers, key = { it.id }) { t ->
                    TrackerCard(
                        tracker = t,
                        now = now,
                        onCheckIn = {
                            scope.launch {
                                Repo.toggleToday(context, t.id)
                                Refresh.updateWidgets(context)
                            }
                        },
                        onSlip = { slipping = t },
                        onEdit = { editing = t },
                        onDelete = { deleting = t },
                    )
                }
                item { HowTo() }
            }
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

    slipping?.let { t ->
        val s = t.stats(now)
        PaperDialog(
            onDismiss = { slipping = null },
            title = "BACK TO DAY ONE?",
            content = {
                Text(
                    "“${t.name}” is at ${plural(s.days, "day")}, ${s.hours}h. A slip isn't failure, it's compost. " +
                        "Your longest streak and total days stay. Day one grows again from right now.",
                    style = PaperText,
                )
            },
            actions = {
                TextButton(onClick = { slipping = null }) {
                    Text("KEEP GROWING", color = Sol.Soil, fontFamily = EliteFamily)
                }
                Spacer(Modifier.width(8.dp))
                Sticker(
                    "PLANT AGAIN",
                    onClick = {
                        scope.launch {
                            Repo.slip(context, t.id)
                            Refresh.updateWidgets(context)
                        }
                        slipping = null
                    },
                    background = Sol.Magenta,
                    foreground = Sol.Bone,
                    shadow = Sol.Soil,
                )
            },
        )
    }

    deleting?.let { t ->
        PaperDialog(
            onDismiss = { deleting = null },
            title = "PULL IT UP?",
            content = {
                Text(
                    "“${t.name}” and its history go with it. Widgets showing it fall back to your first tracker.",
                    style = PaperText,
                )
            },
            actions = {
                TextButton(onClick = { deleting = null }) {
                    Text("KEEP IT", color = Sol.Soil, fontFamily = EliteFamily)
                }
                Spacer(Modifier.width(8.dp))
                Sticker(
                    "PULL IT",
                    onClick = {
                        scope.launch {
                            Repo.delete(context, t.id)
                            Refresh.updateWidgets(context)
                        }
                        deleting = null
                    },
                    background = Sol.Magenta,
                    foreground = Sol.Bone,
                    shadow = Sol.Soil,
                )
            },
        )
    }
}

/** The zine masthead. */
@Composable
private fun Masthead() {
    Column(Modifier.padding(top = 10.dp, bottom = 2.dp)) {
        RansomLabel("SOL-1", seed = 7, size = 46.dp, tilt = -2f)
        Text(
            "DAY ONE. THEN DAY TWO.",
            color = Sol.Magenta,
            fontFamily = MarkerFamily,
            fontSize = 19.sp,
            modifier = Modifier.padding(start = 6.dp, top = 6.dp).rotate(-1.5f),
        )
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

    PaperDialog(
        onDismiss = onDismiss,
        title = if (existing == null) "PLANT A TRACKER" else "EDIT TRACKER",
        content = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text("Name") },
                placeholder = { Text("Sober, No nicotine, Gym, Read…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Sol.Soil,
                    unfocusedTextColor = Sol.Soil,
                    focusedBorderColor = Sol.Soil,
                    unfocusedBorderColor = Sol.Soil.copy(alpha = 0.55f),
                    focusedLabelColor = Sol.Soil,
                    unfocusedLabelColor = Sol.Soil.copy(alpha = 0.6f),
                    cursorColor = Sol.Magenta,
                    focusedPlaceholderColor = Sol.Soil.copy(alpha = 0.45f),
                    unfocusedPlaceholderColor = Sol.Soil.copy(alpha = 0.45f),
                ),
            )
            if (existing == null) {
                Spacer(Modifier.height(10.dp))
                TypeChoice("DAYS SINCE", type == TrackerType.COUNT) { type = TrackerType.COUNT }
                TypeChoice("DAILY HABIT", type == TrackerType.HABIT) { type = TrackerType.HABIT }
            }
            if (type == TrackerType.COUNT) {
                Spacer(Modifier.height(10.dp))
                Text("COUNTING FROM", style = PaperText)
                OutlinedButton(
                    onClick = { showDate = true },
                    modifier = Modifier.padding(top = 4.dp),
                    border = BorderStroke(1.5.dp, Sol.Soil),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Sol.Soil),
                ) {
                    Text(start.format(dateTimeFmt), fontFamily = EliteFamily)
                }
                Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { start = LocalDateTime.now() }) {
                        Text("NOW", color = Sol.Magenta, fontFamily = EliteFamily)
                    }
                    TextButton(onClick = { start = start.with(LocalTime.MIDNIGHT) }) {
                        Text("MIDNIGHT THAT DAY", color = Sol.Magenta, fontFamily = EliteFamily)
                    }
                }
                Text(
                    "Your last drink, last cigarette, or the moment you decided. Days and hours count up from here.",
                    style = PaperText,
                )
            } else {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Tap “Water it” each day you do it. Miss a day and the streak restarts; your history is kept.",
                    style = PaperText,
                )
            }
        },
        actions = {
            TextButton(onClick = onDismiss) {
                Text("NEVERMIND", color = Sol.Soil, fontFamily = EliteFamily)
            }
            Spacer(Modifier.width(8.dp))
            Sticker(
                text = if (existing == null) "PLANT IT" else "SAVE",
                enabled = name.isNotBlank(),
                background = Sol.Lime,
                shadow = Sol.Soil,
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
            )
        },
    )

    if (showDate) {
        val utcMidnight = start.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = utcMidnight)
        val paper = DatePickerDefaults.colors(
            containerColor = Sol.Bone,
            titleContentColor = Sol.Soil,
            headlineContentColor = Sol.Soil,
            weekdayContentColor = Sol.Soil,
            subheadContentColor = Sol.Soil,
            navigationContentColor = Sol.Soil,
            yearContentColor = Sol.Soil,
            currentYearContentColor = Sol.Magenta,
            selectedYearContainerColor = Sol.Magenta,
            selectedYearContentColor = Sol.Bone,
            dayContentColor = Sol.Soil,
            selectedDayContainerColor = Sol.Magenta,
            selectedDayContentColor = Sol.Bone,
            todayContentColor = Sol.Magenta,
            todayDateBorderColor = Sol.Magenta,
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            colors = paper,
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        start = LocalDateTime.of(date, start.toLocalTime())
                    }
                    showDate = false
                }) { Text("OK", color = Sol.Magenta, fontFamily = AntonFamily) }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) {
                    Text("CANCEL", color = Sol.Soil, fontFamily = EliteFamily)
                }
            },
        ) {
            DatePicker(state = state, colors = paper)
        }
    }
}

@Composable
private fun TypeChoice(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(selectedColor = Sol.Magenta, unselectedColor = Sol.Soil),
        )
        Text(label, color = Sol.Soil, fontFamily = AntonFamily, fontSize = 18.sp, letterSpacing = 1.sp)
    }
}
