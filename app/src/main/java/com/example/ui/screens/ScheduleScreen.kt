package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.BroadcastScheduleEntity
import com.example.data.model.RepeatRule
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StudioSectionCard
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCrimson
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun ScheduleScreen(
    schedules: List<BroadcastScheduleEntity>,
    defaultTimezoneId: String,
    prefillSourceLink: String = "",
    onSaveSchedule: (BroadcastScheduleEntity) -> Unit,
    onToggleSchedule: (BroadcastScheduleEntity, Boolean) -> Unit,
    onDeleteSchedule: (Long) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var sourceLink by remember(prefillSourceLink) { mutableStateOf(prefillSourceLink) }
    var repeatRule by remember { mutableStateOf(RepeatRule.ONCE) }
    var customDaysMask by remember { mutableIntStateOf(0b0111110) } // Mon-Fri
    var autoStart by remember { mutableStateOf(true) }
    var autoStop by remember { mutableStateOf(true) }
    var selectedTimezone by remember(defaultTimezoneId) { mutableStateOf(defaultTimezoneId) }
    var reminderMinutes by remember { mutableIntStateOf(10) }

    val defaultStart = remember {
        Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis
    }
    var startMillis by remember { mutableLongStateOf(defaultStart) }
    var endMillis by remember { mutableLongStateOf(defaultStart + 2 * 3600_000L) }

    // Calendar display month
    var displayedMonthOffset by remember { mutableIntStateOf(0) }
    val calMonth = remember(displayedMonthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, displayedMonthOffset)
        }
    }
    val dateFmt = remember { SimpleDateFormat("EEE, MMM dd, yyyy", Locale.US) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val monthTitleFmt = remember { SimpleDateFormat("MMMM yyyy", Locale.US) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) onMessage("Notification permission denied — reminders won't display")
    }

    val scheduledDayNumbers = remember(schedules, displayedMonthOffset) {
        val m = calMonth.get(Calendar.MONTH)
        val y = calMonth.get(Calendar.YEAR)
        schedules.mapNotNull { sc ->
            val c = Calendar.getInstance().apply { timeInMillis = sc.startEpochMillis }
            if (c.get(Calendar.YEAR) == y && c.get(Calendar.MONTH) == m) c.get(Calendar.DAY_OF_MONTH) else null
        }.toSet()
    }

    val timezones = remember {
        listOf(
            TimeZone.getDefault().id,
            "UTC",
            "Asia/Manila",
            "America/New_York",
            "America/Los_Angeles",
            "Europe/London",
            "Asia/Tokyo"
        ).distinct()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Schedule Broadcast", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Auto-start & auto-stop dates, repeat rules, calendar & alerts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Interactive Monthly Calendar Card
        item {
            StudioSectionCard(borderColor = ElectricViolet.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { displayedMonthOffset-- }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month")
                    }
                    Text(
                        monthTitleFmt.format(calMonth.time),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = { displayedMonthOffset++ }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next month")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                val firstDayOfWeek = calMonth.get(Calendar.DAY_OF_WEEK) - 1
                val daysInMonth = calMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
                val selectedCal = remember(startMillis) { Calendar.getInstance().apply { timeInMillis = startMillis } }
                val totalCells = ((firstDayOfWeek + daysInMonth + 6) / 7) * 7

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (week in 0 until totalCells / 7) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (dow in 0..6) {
                                val cellIdx = week * 7 + dow
                                val dayNum = cellIdx - firstDayOfWeek + 1
                                if (dayNum in 1..daysInMonth) {
                                    val isSelected = selectedCal.get(Calendar.YEAR) == calMonth.get(Calendar.YEAR) &&
                                        selectedCal.get(Calendar.MONTH) == calMonth.get(Calendar.MONTH) &&
                                        selectedCal.get(Calendar.DAY_OF_MONTH) == dayNum
                                    val hasEvent = scheduledDayNumbers.contains(dayNum)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .background(if (isSelected) NeonCrimson else Color.Transparent)
                                            .clickable {
                                                val updated = Calendar.getInstance().apply {
                                                    timeInMillis = startMillis
                                                    set(Calendar.YEAR, calMonth.get(Calendar.YEAR))
                                                    set(Calendar.MONTH, calMonth.get(Calendar.MONTH))
                                                    set(Calendar.DAY_OF_MONTH, dayNum)
                                                }
                                                val dur = (endMillis - startMillis).coerceAtLeast(30 * 60_000L)
                                                startMillis = updated.timeInMillis
                                                endMillis = updated.timeInMillis + dur
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (hasEvent) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) Color.White else ElectricViolet)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Create Schedule Form
        item {
            StudioSectionCard {
                Text("New Scheduled Broadcast", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Broadcast Title") },
                    placeholder = { Text("e.g., Sunday Morning 24/7 Loop") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("schedule_title_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = sourceLink,
                    onValueChange = { sourceLink = it },
                    label = { Text("Linked Video / Source URL (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = startMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val dur = (endMillis - startMillis).coerceAtLeast(30 * 60_000L)
                                val next = Calendar.getInstance().apply {
                                    timeInMillis = startMillis
                                    set(y, m, d)
                                }
                                startMillis = next.timeInMillis
                                endMillis = next.timeInMillis + dur
                            },
                            c.get(Calendar.YEAR),
                            c.get(Calendar.MONTH),
                            c.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Date: ${dateFmt.format(Date(startMillis))}")
                }
                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val c = Calendar.getInstance().apply { timeInMillis = startMillis }
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    val dur = (endMillis - startMillis).coerceAtLeast(30 * 60_000L)
                                    val next = Calendar.getInstance().apply {
                                        timeInMillis = startMillis
                                        set(Calendar.HOUR_OF_DAY, h)
                                        set(Calendar.MINUTE, min)
                                    }
                                    startMillis = next.timeInMillis
                                    endMillis = next.timeInMillis + dur
                                },
                                c.get(Calendar.HOUR_OF_DAY),
                                c.get(Calendar.MINUTE),
                                true
                            ).show()
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.AccessTime, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Start ${timeFmt.format(Date(startMillis))}", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val c = Calendar.getInstance().apply { timeInMillis = endMillis }
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    val next = Calendar.getInstance().apply {
                                        timeInMillis = endMillis
                                        set(Calendar.HOUR_OF_DAY, h)
                                        set(Calendar.MINUTE, min)
                                    }
                                    endMillis = next.timeInMillis.coerceAtLeast(startMillis + 15 * 60_000L)
                                },
                                c.get(Calendar.HOUR_OF_DAY),
                                c.get(Calendar.MINUTE),
                                true
                            ).show()
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.AccessTime, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("End ${timeFmt.format(Date(endMillis))}", maxLines = 1)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Repeat Rule", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepeatRule.entries.forEach { rule ->
                        FilterChip(
                            selected = repeatRule == rule,
                            onClick = { repeatRule = rule },
                            label = { Text(rule.label) }
                        )
                    }
                }
                if (repeatRule == RepeatRule.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEachIndexed { idx, label ->
                            val bit = 1 shl idx
                            FilterChip(
                                selected = (customDaysMask and bit) != 0,
                                onClick = { customDaysMask = customDaysMask xor bit },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("Timezone", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    timezones.forEach { tz ->
                        FilterChip(
                            selected = selectedTimezone == tz,
                            onClick = { selectedTimezone = tz },
                            label = { Text(tz.substringAfterLast('/')) }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Auto-Start Broadcast", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = autoStart, onCheckedChange = { autoStart = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Auto-Stop at End Time", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = autoStop, onCheckedChange = { autoStop = it })
                }

                Spacer(Modifier.height(8.dp))
                GradientActionButton(
                    text = "Save Schedule & Set Alert",
                    icon = Icons.Default.Notifications,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        onSaveSchedule(
                            BroadcastScheduleEntity(
                                title = title.trim().ifBlank { "Scheduled 24/7 Live" },
                                sourceLink = sourceLink.trim(),
                                startEpochMillis = startMillis,
                                endEpochMillis = endMillis,
                                repeatRule = repeatRule.name,
                                customDaysMask = if (repeatRule == RepeatRule.CUSTOM) customDaysMask else 0,
                                timezoneId = selectedTimezone,
                                autoStart = autoStart,
                                autoStop = autoStop,
                                reminderMinutesBefore = reminderMinutes,
                                targetBothFacebook = true,
                                enabled = true
                            )
                        )
                        title = ""
                    },
                    testTag = "save_schedule_button"
                )
            }
        }

        // Upcoming List
        item {
            Text(
                text = "Upcoming Schedules (${schedules.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (schedules.isEmpty()) {
            item {
                StudioSectionCard {
                    EmptyStudioState(
                        icon = Icons.Default.CalendarMonth,
                        title = "No schedules yet",
                        subtitle = "Schedule daily loops, weekend shows, or your Dec 31 New Year Countdown broadcast."
                    )
                }
            }
        } else {
            items(schedules, key = { it.id }) { sc ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sc.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${dateFmt.format(Date(sc.startEpochMillis))} • ${timeFmt.format(Date(sc.startEpochMillis))}–${timeFmt.format(Date(sc.endEpochMillis))}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${sc.repeatRule} • ${sc.timezoneId.substringAfterLast('/')} • Alert ${sc.reminderMinutesBefore}m prior",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricViolet
                            )
                        }
                        Switch(
                            checked = sc.enabled,
                            onCheckedChange = { onToggleSchedule(sc, it) }
                        )
                        IconButton(onClick = { onDeleteSchedule(sc.id) }) {
                            Icon(
                                Icons.Default.Delete,
                                stringResource(R.string.cd_delete_item),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
