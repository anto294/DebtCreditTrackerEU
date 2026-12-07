package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderSettings

/**
 * Reminder of a single loan: a checkbox turns it on or off and, when on, the lead time is the app
 * setting or a number of days before each due date.
 * [selected] is null for the app setting, [Position.REMINDER_OFF] for off.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderChoice(selected: Int?, onSelect: (Int?) -> Unit) {
    val enabled = selected != Position.REMINDER_OFF
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = enabled,
                role = Role.Checkbox,
                onValueChange = { onSelect(if (it) null else Position.REMINDER_OFF) },
            )
            .testTag("loan-reminder-enabled"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // The row handles the click: the checkbox only shows the state.
        Checkbox(checked = enabled, onCheckedChange = null)
        Text(stringResource(R.string.reminder_enabled), style = MaterialTheme.typography.titleMedium)
    }
    if (enabled) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.reminder_app_setting)) },
                modifier = Modifier.testTag("loan-reminder-default"),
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
}
