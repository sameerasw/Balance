package com.sameerasw.balance.ui.components

import android.text.format.DateFormat
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.RichTimePickerDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.TimePickerDisplayMode
import androidx.compose.material3.TimeScroll
import androidx.compose.material3.isInputValid
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import com.sameerasw.balance.R
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

// Changes only the date of [initialMillis], keeping its time of day.
@Composable
fun TransactionDatePickerDialog(
    initialMillis: Long,
    onConfirm: (Long) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val view = LocalView.current
    val zone = ZoneId.systemDefault()
    val initial = remember(initialMillis) { Instant.ofEpochMilli(initialMillis).atZone(zone) }

    // DatePicker works in UTC midnights, so the local date is shifted onto UTC before and after.
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = initial.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis != null,
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    state.selectedDateMillis?.let { utcMidnight ->
                        val date = Instant.ofEpochMilli(utcMidnight).atZone(ZoneOffset.UTC).toLocalDate()
                        onConfirm(initial.with(date).toInstant().toEpochMilli())
                    }
                },
            ) { Text(stringResource(R.string.action_done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(R.string.action_cancel)) }
        },
    ) {
        DatePicker(state = state)
    }
}

// Changes only the time of day of [initialMillis], keeping its date. Opens on the scroll wheels.
@Composable
fun TransactionTimePickerDialog(
    initialMillis: Long,
    onConfirm: (Long) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val zone = ZoneId.systemDefault()
    val initial = remember(initialMillis) { Instant.ofEpochMilli(initialMillis).atZone(zone) }
    val state =
        rememberTimePickerState(
            initialHour = initial.hour,
            initialMinute = initial.minute,
            is24Hour = DateFormat.is24HourFormat(context),
        )
    var isScrollMode by rememberSaveable { mutableStateOf(true) }
    val displayMode = if (isScrollMode) TimePickerDisplayMode.Scroll else TimePickerDisplayMode.Input

    RichTimePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                enabled = state.isInputValid,
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    val picked = initial.withHour(state.hour).withMinute(state.minute).withSecond(0).withNano(0)
                    onConfirm(picked.toInstant().toEpochMilli())
                },
            ) { Text(stringResource(R.string.action_done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(R.string.action_cancel)) }
        },
        modeToggleButton = {
            TimePickerDialogDefaults.ScrollDisplayModeToggle(
                onDisplayModeChange = { isScrollMode = !isScrollMode },
                displayMode = displayMode,
            )
        },
    ) {
        if (displayMode == TimePickerDisplayMode.Input) {
            TimeInput(state = state, shapes = TimePickerDefaults.shapes())
        } else {
            TimeScroll(state = state, shapes = TimePickerDefaults.shapes())
        }
    }
}
