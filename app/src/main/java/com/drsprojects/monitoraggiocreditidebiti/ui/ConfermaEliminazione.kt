package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

/** Conferma dell'eliminazione definitiva di una posizione archiviata. */
@Composable
fun ConfermaEliminazione(nome: String, onConferma: () -> Unit, onAnnulla: () -> Unit) {
    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text(stringResource(R.string.eliminare_titolo, nome)) },
        text = { Text(stringResource(R.string.eliminare_testo)) },
        confirmButton = {
            TextButton(onClick = onConferma, modifier = Modifier.testTag("conferma-elimina")) {
                Text(stringResource(R.string.elimina))
            }
        },
        dismissButton = { TextButton(onClick = onAnnulla) { Text(stringResource(R.string.annulla)) } },
    )
}
