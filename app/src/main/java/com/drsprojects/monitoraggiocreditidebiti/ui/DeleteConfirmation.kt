package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R
import kotlinx.coroutines.delay

/** Text of a dialog. It scrolls: a long one, with large text or in landscape, was cut off at the end. */
@Composable
fun DialogText(text: String) {
    Text(text, Modifier.verticalScroll(rememberScrollState()))
}

/** Seconds before the permanent deletion can be confirmed. */
const val DELETE_DELAY_SECONDS = 5

/**
 * Confirmation dialog. With [delaySeconds] > 0 the confirm button is disabled
 * until the countdown ends, to avoid accidental taps on destructive actions.
 */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    delaySeconds: Int = 0,
    tag: String = "confirm",
) {
    var remaining by remember { mutableIntStateOf(delaySeconds) }
    LaunchedEffect(delaySeconds) {
        while (remaining > 0) {
            delay(1_000)
            remaining--
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { DialogText(text) },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = remaining == 0, modifier = Modifier.testTag(tag)) {
                Text(if (remaining > 0) stringResource(R.string.action_in_seconds, confirmLabel, remaining) else confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("dismiss")) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Confirmation of the permanent deletion of an archived position (with a 5 second wait). */
@Composable
fun DeleteConfirmation(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.delete_title, name),
        text = stringResource(R.string.delete_text),
        confirmLabel = stringResource(R.string.delete),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        delaySeconds = DELETE_DELAY_SECONDS,
        tag = "confirm-delete",
    )
}

/** Confirmation of archiving a position. */
@Composable
fun ArchiveConfirmation(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.archive_title, name),
        text = stringResource(R.string.archive_text),
        confirmLabel = stringResource(R.string.archive_action),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        tag = "confirm-archive",
    )
}

/** Confirmation of moving an archived position back to the active ones. */
@Composable
fun RestoreConfirmation(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.restore_position_title, name),
        text = stringResource(R.string.restore_position_text),
        confirmLabel = stringResource(R.string.restore),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        tag = "confirm-restore",
    )
}
