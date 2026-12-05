package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.drsprojects.monitoraggiocreditidebiti.R

private val Sections = listOf(
    R.string.privacy_controller to R.string.privacy_controller_contact,
    R.string.privacy_data to R.string.privacy_data_text,
    R.string.privacy_storage to R.string.privacy_storage_text,
    R.string.privacy_off_device to R.string.privacy_off_device_text,
    R.string.privacy_third_parties to R.string.privacy_third_parties_text,
    R.string.privacy_permissions to R.string.privacy_permissions_text,
    R.string.privacy_retention to R.string.privacy_retention_text,
    R.string.privacy_rights to R.string.privacy_rights_text,
    R.string.privacy_calculations to R.string.privacy_calculations_text,
)

/** Full-screen privacy policy, available offline. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyDialog(onClose: () -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        DialogSystemBars()
        Scaffold(
            modifier = Modifier.fillMaxSize().testTag("privacy"),
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.privacy_title)) },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    stringResource(R.string.privacy_last_updated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Sections.forEach { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(section.first),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(stringResource(section.second), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/** Settings entry that opens the privacy policy. */
@Composable
fun PrivacySection() {
    var open by rememberSaveable { mutableStateOf(false) }
    FilledTonalButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth().testTag("open-privacy")) {
        Text(stringResource(R.string.privacy_title))
    }
    if (open) PrivacyDialog(onClose = { open = false })
}
