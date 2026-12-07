package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderSettings

/**
 * Reminder of a single loan: the app setting, off, or a number of days before each due date.
 * [selected] is null for the app setting, [Position.REMINDER_OFF] for off.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderChoice(selected: Int?, onSelect: (Int?) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.reminder_app_setting)) },
            modifier = Modifier.testTag("loan-reminder-default"),
        )
        FilterChip(
            selected = selected == Position.REMINDER_OFF,
            onClick = { onSelect(Position.REMINDER_OFF) },
            label = { Text(stringResource(R.string.reminder_off)) },
            modifier = Modifier.testTag("loan-reminder-off"),
        )
        ReminderSettings.LEAD_CHOICES.forEach { days ->
            FilterChip(
                selected = selected == days,
                onClick = { onSelect(days) },
                label = { Text(pluralStringResource(R.plurals.days, days, days)) },
                modifier = Modifier.testTag("loan-reminder-$days"),
            )
        }
    }
}
