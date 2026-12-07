package com.drsprojects.monitoraggiocreditidebiti.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.SingleChoiceSegmentedButtonRowScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.BellRing
import com.composables.icons.lucide.CircleDot
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Repeat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.notifications.Notifier
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderSettings

/** A labelled row of segmented buttons, with an icon next to the label. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceGroup(icon: ImageVector, label: String, buttons: @Composable SingleChoiceSegmentedButtonRowScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth(), content = buttons)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSection(settings: ReminderSettings, onChange: (ReminderSettings) -> Unit) {
    val context = LocalContext.current
    var denied by remember { mutableStateOf(false) }
    // The permission can be revoked from the system settings while the switch stays on: look again on return.
    var permitted by remember { mutableStateOf(Notifier.hasPermission(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { permitted = Notifier.hasPermission(context) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        permitted = granted
        if (granted) onChange(settings.copy(enabled = true))
    }
    // Reminders that cannot be shown are off, whatever the saved setting says.
    val active = settings.enabled && permitted

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Lucide.Bell, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            ToggleRow(
                title = stringResource(R.string.reminders),
                description = stringResource(R.string.reminders_description),
                checked = active,
                onCheckedChange = { enabled ->
                    if (enabled && !Notifier.hasPermission(context) &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                        request.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onChange(settings.copy(enabled = enabled))
                    }
                },
                tag = "reminders",
                modifier = Modifier.weight(1f),
            )
        }
        if (active) {
            ChoiceGroup(Lucide.BellRing, stringResource(R.string.reminder_before)) {
                val choices = ReminderSettings.LEAD_CHOICES
                choices.forEachIndexed { index, days ->
                    SegmentedButton(
                        selected = settings.leadDays == days,
                        onClick = { onChange(settings.copy(leadDays = days)) },
                        shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                        label = { Text(pluralStringResource(R.plurals.days, days, days)) },
                        modifier = Modifier.testTag("lead-$days"),
                    )
                }
            }
            ChoiceGroup(Lucide.Repeat, stringResource(R.string.reminder_overdue)) {
                val choices = ReminderSettings.OVERDUE_CHOICES
                choices.forEachIndexed { index, days ->
                    SegmentedButton(
                        selected = settings.overdueEvery == days,
                        onClick = { onChange(settings.copy(overdueEvery = days)) },
                        shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                        label = {
                            Text(
                                if (days == 0) {
                                    stringResource(R.string.reminder_overdue_never)
                                } else {
                                    pluralStringResource(R.plurals.every_days, days, days)
                                },
                            )
                        },
                        modifier = Modifier.testTag("overdue-every-$days"),
                    )
                }
            }
            Text(
                stringResource(R.string.reminder_overdue_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Lucide.CircleDot, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                ToggleRow(
                    title = stringResource(R.string.icon_dot),
                    description = stringResource(R.string.icon_dot_description),
                    checked = settings.badge,
                    onCheckedChange = { onChange(settings.copy(badge = it)) },
                    tag = "icon-dot",
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (denied || (settings.enabled && !permitted)) {
            Text(
                stringResource(if (denied) R.string.permission_denied else R.string.permission_revoked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                },
            ) { Text(stringResource(R.string.open_notification_settings)) }
        }
    }
}
