package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Attachment
import com.drsprojects.monitoraggiocreditidebiti.data.Position

/** Shows a document, or says why it cannot: it is not on this phone, or no app opens it. */
private fun open(context: Context, document: Intent?) {
    val problem = if (document == null) {
        R.string.attachment_missing
    } else {
        try {
            context.startActivity(document)
            return
        } catch (_: ActivityNotFoundException) {
            R.string.attachment_no_app
        }
    }
    Toast.makeText(context, problem, Toast.LENGTH_LONG).show()
}

/** Documents of a position (contract, receipts): added from the device, opened with any app. */
@Composable
fun AttachmentsCard(position: Position, vm: LedgerViewModel) {
    val context = LocalContext.current
    val attachments by remember(position.id) { vm.observeAttachments(position.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val failed by vm.attachmentError.collectAsStateWithLifecycle()
    var toRemove by remember { mutableStateOf<Attachment?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) vm.addAttachment(position, uri)
    }

    if (failed) {
        val message = stringResource(R.string.attachment_failed)
        LaunchedEffect(Unit) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            vm.dismissAttachmentError()
        }
    }

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SideBySide(
                Modifier.fillMaxWidth(),
                minStartFraction = 0.4f,
                start = { Text(stringResource(R.string.attachments_title), style = MaterialTheme.typography.titleSmall) },
                end = {
                    // In a Box: once stacked the button stays at its own size, at the start.
                    Box {
                        if (!position.archived) {
                            TextButton(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.testTag("add-attachment")) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Text(stringResource(R.string.attachment_add))
                            }
                        }
                    }
                },
            )
            if (attachments.isEmpty()) {
                Text(
                    stringResource(R.string.attachments_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            attachments.forEach { attachment ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        attachment.name,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClickLabel = stringResource(R.string.open_file), role = Role.Button) {
                                open(context, vm.viewIntent(attachment))
                            }
                            .padding(vertical = 8.dp),
                    )
                    if (!position.archived) {
                        IconButton(onClick = { toRemove = attachment }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.attachment_remove))
                        }
                    }
                }
            }
            Text(
                stringResource(R.string.attachments_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    toRemove?.let { attachment ->
        ConfirmDialog(
            title = stringResource(R.string.attachment_remove),
            text = stringResource(R.string.attachment_remove_text, attachment.name),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                vm.removeAttachment(attachment)
                toRemove = null
            },
            onDismiss = { toRemove = null },
            tag = "confirm-attachment",
        )
    }
}
