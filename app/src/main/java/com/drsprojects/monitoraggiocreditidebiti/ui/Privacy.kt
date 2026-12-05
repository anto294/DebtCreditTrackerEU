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

private val Sezioni = listOf(
    R.string.privacy_titolare to R.string.privacy_titolare_dati,
    R.string.privacy_dati to R.string.privacy_dati_testo,
    R.string.privacy_dove to R.string.privacy_dove_testo,
    R.string.privacy_uscita to R.string.privacy_uscita_testo,
    R.string.privacy_terzi to R.string.privacy_terzi_testo,
    R.string.privacy_permessi to R.string.privacy_permessi_testo,
    R.string.privacy_conservazione to R.string.privacy_conservazione_testo,
    R.string.privacy_diritti to R.string.privacy_diritti_testo,
    R.string.privacy_calcoli to R.string.privacy_calcoli_testo,
)

/** Informativa privacy a schermo intero, disponibile anche senza connessione. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyDialog(onChiudi: () -> Unit) {
    Dialog(
        onDismissRequest = onChiudi,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BarreDiSistemaDialogo()
        Scaffold(
            modifier = Modifier.fillMaxSize().testTag("privacy"),
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.privacy_titolo)) },
                    navigationIcon = {
                        IconButton(onClick = onChiudi) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.chiudi))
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
                    stringResource(R.string.privacy_aggiornata),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Sezioni.forEach { (titolo, testo) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(titolo),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(stringResource(testo), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/** Voce delle Impostazioni che apre l'informativa. */
@Composable
fun SezionePrivacy() {
    var aperta by rememberSaveable { mutableStateOf(false) }
    FilledTonalButton(onClick = { aperta = true }, modifier = Modifier.fillMaxWidth().testTag("apri-privacy")) {
        Text(stringResource(R.string.privacy_titolo))
    }
    if (aperta) PrivacyDialog(onChiudi = { aperta = false })
}
