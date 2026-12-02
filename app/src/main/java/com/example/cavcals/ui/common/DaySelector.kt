package com.example.cavcals.ui.common

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.cavcals.R
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/**
 * ‹ [date] › row used by the Calendar and Macro tabs. Tapping the date opens a date picker.
 * [onDayChange] always receives local midnight of the chosen day.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaySelector(day: Date, onDayChange: (Date) -> Unit, modifier: Modifier = Modifier) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        TextButton(onClick = { onDayChange(shiftDay(day, -1)) }) { Text("‹") }
        OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
            Text(DateFormat.getDateInstance(DateFormat.FULL).format(day))
        }
        TextButton(onClick = { onDayChange(shiftDay(day, 1)) }) { Text("›") }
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
