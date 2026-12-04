package com.example.cavcals.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.cavcals.R
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Week strip used by the Calendar and Macro tabs: the month (tap it for a date picker), arrows
 * to move a week, and seven day bubbles. Swiping the strip sideways also moves a week.
 * [onDayChange] always receives local midnight of the chosen day.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaySelector(day: Date, onDayChange: (Date) -> Unit, modifier: Modifier = Modifier) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val today = startOfToday()
    val week = remember(day) { weekOf(day) }
    val monthFormat = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClickLabel = stringResource(R.string.day_pick_date)) { showDatePicker = true }
                    .padding(vertical = 4.dp, horizontal = 2.dp),
            ) {
                Text(monthFormat.format(day), style = MaterialTheme.typography.titleLarge)
                Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            if (day != today) {
                TextButton(onClick = { onDayChange(today) }) {
                    Text(stringResource(R.string.day_today), style = MaterialTheme.typography.labelLarge)
                }
            }
            FilledTonalIconButton(onClick = { onDayChange(shiftDay(day, -7)) }) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = stringResource(R.string.day_previous_week))
            }
            FilledTonalIconButton(onClick = { onDayChange(shiftDay(day, 7)) }) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(R.string.day_next_week))
            }
        }

        var dragTotal by remember { mutableStateOf(0f) }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(day) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragTotal = 0f },
                        onHorizontalDrag = { _, amount -> dragTotal += amount },
                        onDragEnd = {
                            if (dragTotal > 120f) onDayChange(shiftDay(day, -7))
                            else if (dragTotal < -120f) onDayChange(shiftDay(day, 7))
                        },
                    )
                },
        ) {
            week.forEach { d ->
                DayBubble(
                    date = d,
                    selected = d == day,
                    isToday = d == today,
                    onClick = { onDayChange(d) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showDatePicker) {
        // The picker works in UTC midnight, so the selected local day is converted before seeding it.
        val local = Calendar.getInstance().apply { time = day }
        val initialUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtc)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onDayChange(localDayFromPicker(it)) }
                    showDatePicker = false
                }) { Text(stringResource(R.string.profile_pick_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.profile_pick_cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DayBubble(date: Date, selected: Boolean, isToday: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val weekday = remember(date) { SimpleDateFormat("EEE", Locale.getDefault()).format(date) }
    val number = remember(date) { Calendar.getInstance().apply { time = date }.get(Calendar.DAY_OF_MONTH).toString() }
    val fullDate = remember(date) { DateFormat.getDateInstance(DateFormat.FULL).format(date) }

    val container by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        label = "dayBg",
    )
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val border = if (isToday && !selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null

    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(container)
            .then(if (border != null) Modifier.border(border, MaterialTheme.shapes.medium) else Modifier)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .semantics { contentDescription = fullDate }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            weekday.take(3),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) content else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(number, style = MaterialTheme.typography.titleLarge, color = content)
        Spacer(Modifier.height(4.dp))
        // Little dot under today, like a calendar app.
        Spacer(
            Modifier
                .width(5.dp)
                .height(5.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(if (isToday) (if (selected) content else MaterialTheme.colorScheme.primary) else Color.Transparent),
        )
    }
}

/** The seven local midnights of the week containing [day], starting on the locale's first weekday. */
fun weekOf(day: Date): List<Date> {
    val cal = Calendar.getInstance().apply { time = day }
    val offset = (cal.get(Calendar.DAY_OF_WEEK) - cal.firstDayOfWeek + 7) % 7
    val start = shiftDay(day, -offset)
    return (0 until 7).map { shiftDay(start, it) }
}

fun startOfToday(): Date = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.time

fun shiftDay(day: Date, days: Int): Date = Calendar.getInstance().apply {
    time = day
    add(Calendar.DAY_OF_MONTH, days)
}.time

/** The Material date picker reports UTC midnight; convert that calendar date to local midnight. */
fun localDayFromPicker(utcMillis: Long): Date {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    return Calendar.getInstance().apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
    }.time
}
