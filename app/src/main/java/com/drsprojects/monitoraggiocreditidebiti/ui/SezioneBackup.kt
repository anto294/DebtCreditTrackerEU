package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/** Esportazione e ripristino di tutti i dati in un file scelto dall'utente. */
@Composable
fun SezioneBackup(
    messaggio: Messaggio?,
    onEsporta: (Uri) -> Unit,
    onImporta: (Uri) -> Unit,
) {
    var daImportare by remember { mutableStateOf<Uri?>(null) }
    val salva = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) onEsporta(it)
    }
    val apri = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { daImportare = it }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.backup), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.backup_avviso),
            style = MaterialTheme.typography.bodySmall,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { salva.launch("backup-rate-${LocalDate.now()}.json") },
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.esporta)) }
            FilledTonalButton(
                onClick = { apri.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.importa)) }
        }
        if (messaggio != null) {
            Text(stringResource(messaggio.testo, messaggio.numero), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
    }

    val origine = daImportare
    if (origine != null) {
        AlertDialog(
            onDismissRequest = { daImportare = null },
            title = { Text(stringResource(R.string.ripristinare_titolo)) },
            text = { Text(stringResource(R.string.ripristinare_testo)) },
            confirmButton = {
                TextButton(onClick = {
                    daImportare = null
                    onImporta(origine)
                }) { Text(stringResource(R.string.sostituisci)) }
            },
            dismissButton = { TextButton(onClick = { daImportare = null }) { Text(stringResource(R.string.annulla)) } },
        )
    }
}
