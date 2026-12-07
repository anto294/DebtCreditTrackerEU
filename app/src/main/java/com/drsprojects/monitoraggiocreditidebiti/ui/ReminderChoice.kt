package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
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

/** A checkbox with its label; the whole row is the touch target. */
@Composable
private fun CheckRow(label: String, checked: Boolean, tag: String, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // The row handles the click: the checkbox only shows the state.
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/**
 * Reminder of a single loan: a checkbox turns it on or off and, when on, any of the lead times
 * (or the app setting) can be ticked.
 * [selected] is null for the app setting, empty for off, otherwise the days before each due date.
 */
@Composable
fun ReminderChoice(selected: List<Int>?, onSelect: (List<Int>?) -> Unit) {
    val enabled = selected?.isEmpty() != true
    Column {
        CheckRow(
            label = stringResource(R.string.reminder_enabled),
            checked = enabled,
            tag = "loan-reminder-enabled",
            onChange = { onSelect(if (it) null else emptyList()) },
        )
        if (enabled) {
            Column(Modifier.padding(start = 16.dp)) {
                CheckRow(
                    label = stringResource(R.string.reminder_app_setting),
                    checked = selected == null,
                    tag = "loan-reminder-default",
                    // Unticking it has no meaning on its own: pick a lead time instead.
                    onChange = { if (it) onSelect(null) },
                )
                Position.REMINDER_LEADS.forEach { days ->
                    CheckRow(
                        label = pluralStringResource(R.plurals.days_before, days, days),
                        checked = selected?.contains(days) == true,
                        tag = "loan-reminder-$days",
                        onChange = { on ->
                            val leads = selected.orEmpty().toMutableSet()
                            if (on) leads += days else leads -= days
                            // Nothing ticked falls back to the app setting rather than to "off".
                            onSelect(leads.sorted().ifEmpty { null })
                        },
                    )
                }
            }
        }
    }
}
