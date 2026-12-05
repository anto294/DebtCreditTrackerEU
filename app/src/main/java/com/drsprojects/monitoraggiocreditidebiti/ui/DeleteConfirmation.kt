package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

/** Confirmation of the permanent deletion of an archived position. */
@Composable
fun DeleteConfirmation(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.eliminare_titolo, name)) },
        text = { Text(stringResource(R.string.eliminare_testo)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("confirm-delete")) {
                Text(stringResource(R.string.elimina))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.annulla)) } },
    )
}
