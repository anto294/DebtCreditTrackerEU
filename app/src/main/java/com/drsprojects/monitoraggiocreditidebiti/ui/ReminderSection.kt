package com.drsprojects.monitoraggiocreditidebiti.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.notifications.Notifier
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSection(settings: ReminderSettings, onChange: (ReminderSettings) -> Unit) {
    val context = LocalContext.current
    var denied by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (granted) onChange(settings.copy(enabled = true))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.promemoria), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.promemoria_descrizione), style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                checked = settings.enabled,
                onCheckedChange = { enabled ->
                    if (enabled && !Notifier.hasPermission(context) &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                        request.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onChange(settings.copy(enabled = enabled))
                    }
                },
                modifier = Modifier.testTag("reminders"),
            )
        }
        if (settings.enabled) {
            val choices = ReminderSettings.LEAD_CHOICES
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                choices.forEachIndexed { index, days ->
                    SegmentedButton(
                        selected = settings.leadDays == days,
                        onClick = { onChange(settings.copy(leadDays = days)) },
                        shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                        label = { Text(pluralStringResource(R.plurals.giorni, days, days)) },
                    )
                }
            }
        }
        if (denied) {
            Text(
                stringResource(R.string.permesso_negato),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
