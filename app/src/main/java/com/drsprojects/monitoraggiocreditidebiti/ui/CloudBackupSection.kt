package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

/**
 * The switch for the copy to the Google account. Turning it on needs an explicit confirmation that says what
 * leaves the device; turning it off is immediate.
 */
@Composable
fun CloudBackupSection(enabled: Boolean, onChange: (Boolean) -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }

    ToggleRow(
        title = stringResource(R.string.cloud_backup),
        description = stringResource(R.string.cloud_backup_description),
        checked = enabled,
        onCheckedChange = { wanted -> if (wanted) confirming = true else onChange(false) },
        tag = "cloud-backup",
    )

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.cloud_backup_confirm_title)) },
            text = { DialogText(stringResource(R.string.cloud_backup_confirm_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        onChange(true)
                    },
                ) { Text(stringResource(R.string.cloud_backup_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
