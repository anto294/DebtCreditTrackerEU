package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R

private const val MIN_PASSWORD_LENGTH = 8

/** Optional password for the exported file: empty means an unencrypted file. */
@Composable
fun ExportPasswordDialog(onDismiss: () -> Unit, onConfirm: (CharArray) -> Unit) {
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    val tooShort = password.isNotEmpty() && password.length < MIN_PASSWORD_LENGTH
    val mismatch = password != repeat
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_password_title)) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.backup_password_help), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.backup_password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = tooShort,
                    supportingText = if (tooShort) {
                        { Text(stringResource(R.string.backup_password_short, MIN_PASSWORD_LENGTH)) }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth().testTag("backup-password"),
                )
                OutlinedTextField(
                    value = repeat,
                    onValueChange = { repeat = it },
                    label = { Text(stringResource(R.string.backup_password_repeat)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = mismatch && repeat.isNotEmpty(),
                    supportingText = if (mismatch && repeat.isNotEmpty()) {
                        { Text(stringResource(R.string.backup_password_mismatch)) }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth().testTag("backup-password-repeat"),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !tooShort && !mismatch,
                onClick = { onConfirm(password.toCharArray()) },
                modifier = Modifier.testTag("backup-password-confirm"),
            ) { Text(stringResource(R.string.export_data)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Asks for the password of an encrypted backup; [busy] while the one just typed is being tried. */
@Composable
fun ImportPasswordDialog(
    wrongPassword: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit,
    busy: Boolean = false,
) {
    var password by remember { mutableStateOf("") }
    // The error refers to the last submitted password: hide it as soon as the user edits the field.
    var edited by remember { mutableStateOf(false) }
    val showError = wrongPassword && !edited && !busy
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_password_needed)) },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        edited = true
                    },
                    label = { Text(stringResource(R.string.backup_password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = showError,
                    supportingText = if (showError) {
                        { Text(stringResource(R.string.backup_wrong_password)) }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth().testTag("backup-import-password"),
                )
                // Turning the password into a key takes seconds on a slow phone: show that it is working.
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = password.isNotEmpty() && !busy,
                modifier = Modifier.testTag("backup-import-confirm"),
                onClick = {
                    edited = false
                    onConfirm(password.toCharArray())
                },
            ) { Text(stringResource(R.string.import_data)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
