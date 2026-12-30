package com.drsprojects.monitoraggiocreditidebiti.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.BellRing
import com.composables.icons.lucide.CircleDot
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Repeat
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.notifications.Notifier
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderSettings

/** A card with the same look as the sections of the loan form. */
@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }
}

/** A labelled group of chips, with an icon next to the label. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipGroup(icon: ImageVector, label: String, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
    }
}

/** A switch row with an icon next to it. */
@Composable
private fun IconToggle(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        ToggleRow(
            title = title,
            description = description,
            checked = checked,
            onCheckedChange = onCheckedChange,
            tag = tag,
            modifier = Modifier.weight(1f),
        )
    }
}

private enum class Request { REMINDERS, DOT }

/** The page of the system settings with the notifications of the app; before Android 8 it is inside the app page. */
private fun notificationSettings(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    }

/**
 * Two independent cards: the reminders (before the due date and when late) and the dot on the app
 * icon. Both need the notification permission.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSection(settings: ReminderSettings, onChange: (ReminderSettings) -> Unit) {
    val context = LocalContext.current
    var denied by remember { mutableStateOf(false) }
    var requested by remember { mutableStateOf(Request.REMINDERS) }
    // The permission can be given or revoked in the system settings: look again on return.
    var permitted by remember { mutableStateOf(Notifier.hasPermission(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permitted = Notifier.hasPermission(context)
        if (permitted) denied = false
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        permitted = granted
        if (granted) {
            onChange(
                if (requested == Request.REMINDERS) settings.copy(enabled = true) else settings.copy(badge = true),
            )
        }
    }
    fun switchOn(which: Request, apply: () -> Unit) {
        when {
            Notifier.hasPermission(context) -> apply()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                requested = which
                request.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            // Before Android 13 there is nothing to ask: only the user can turn them on, in the system settings.
            else -> {
                apply()
                denied = true
            }
        }
    }
    // Notifications that cannot be shown are off, whatever the saved setting says.
    val remindersActive = settings.enabled && permitted
    val dotActive = settings.badge && permitted

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsCard {
            IconToggle(
                icon = Lucide.Bell,
                title = stringResource(R.string.reminders),
                description = stringResource(R.string.reminders_description),
                checked = remindersActive,
                onCheckedChange = { on ->
                    if (on) switchOn(Request.REMINDERS) { onChange(settings.copy(enabled = true)) } else {
                        onChange(settings.copy(enabled = false))
                    }
                },
                tag = "reminders",
            )
            if (remindersActive) {
                ChipGroup(Lucide.BellRing, stringResource(R.string.reminder_before)) {
                    ReminderSettings.LEAD_CHOICES.forEach { days ->
                        FilterChip(
                            selected = settings.leadDays == days,
                            onClick = { onChange(settings.copy(leadDays = days)) },
                            label = { Text(pluralStringResource(R.plurals.days, days, days)) },
                            modifier = Modifier.testTag("lead-$days"),
                        )
                    }
                }
                ChipGroup(Lucide.Repeat, stringResource(R.string.reminder_overdue)) {
                    ReminderSettings.OVERDUE_CHOICES.forEach { days ->
                        FilterChip(
                            selected = settings.overdueEvery == days,
                            onClick = { onChange(settings.copy(overdueEvery = days)) },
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
            }
        }
        SettingsCard {
            IconToggle(
                icon = Lucide.CircleDot,
                title = stringResource(R.string.icon_dot),
                description = stringResource(R.string.icon_dot_description),
                checked = dotActive,
                onCheckedChange = { on ->
                    if (on) switchOn(Request.DOT) { onChange(settings.copy(badge = true)) } else {
                        onChange(settings.copy(badge = false))
                    }
                },
                tag = "icon-dot",
            )
        }
        if (denied || (settings.enabled && !permitted)) {
            Text(
                stringResource(if (denied) R.string.permission_denied else R.string.permission_revoked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = { context.startActivity(notificationSettings(context)) }) {
                Text(stringResource(R.string.open_notification_settings))
            }
        }
    }
}
