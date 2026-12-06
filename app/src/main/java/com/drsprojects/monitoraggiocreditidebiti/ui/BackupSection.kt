package com.drsprojects.monitoraggiocreditidebiti.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import java.time.LocalDate

/** Export and restore of all data in a file chosen by the user. */
@Composable
fun BackupSection(
    message: UiMessage?,
    onExport: (Uri, CharArray) -> Unit,
    onImport: (Uri) -> Unit,
    passwordRequest: Uri? = null,
    onPassword: (Uri, CharArray) -> Unit = { _, _ -> },
    onCancelPassword: () -> Unit = {},
) {
    var pendingImport by rememberSaveable { mutableStateOf<Uri?>(null) }
    var askExportPassword by rememberSaveable { mutableStateOf(false) }
    // Password chosen for the export, kept until the user has picked where to save the file.
    var exportPassword by remember { mutableStateOf(CharArray(0)) }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) onExport(it, exportPassword)
        exportPassword = CharArray(0)
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { pendingImport = it }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.backup), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.backup_warning), style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { askExportPassword = true },
                modifier = Modifier.weight(1f).testTag("export-backup"),
            ) { Text(stringResource(R.string.export_data)) }
            FilledTonalButton(
                onClick = { pick.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.import_data)) }
        }
        if (message != null) {
            Text(
                stringResource(message.textRes, message.number),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }

    if (askExportPassword) {
        ExportPasswordDialog(
            onDismiss = { askExportPassword = false },
            onConfirm = { password ->
                askExportPassword = false
                exportPassword = password
                create.launch("payments-backup-${LocalDate.now()}.json")
            },
        )
    }
    if (passwordRequest != null) {
        ImportPasswordDialog(
            wrongPassword = message?.textRes == R.string.backup_wrong_password,
            onDismiss = onCancelPassword,
            onConfirm = { onPassword(passwordRequest, it) },
        )
    }

    val source = pendingImport
    if (source != null) {
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.restore_title)) },
            text = { Text(stringResource(R.string.restore_text)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    onImport(source)
                }) { Text(stringResource(R.string.replace)) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
