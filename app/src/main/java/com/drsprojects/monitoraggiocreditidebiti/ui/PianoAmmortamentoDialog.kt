package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.drsprojects.monitoraggiocreditidebiti.domain.Csv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento

/** Larghezze relative delle colonne: numero, scadenza, rata, capitale, interessi, residuo. */
private val Pesi = listOf(0.6f, 1.35f, 1.1f, 1.1f, 1.05f, 1.45f)

/** Tabella a schermo intero con il piano di ammortamento stimato. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PianoAmmortamentoDialog(posizione: Posizione, onChiudi: () -> Unit) {
    val piano = remember(posizione) { Ammortamento.piano(posizione) }
    val totaleRate = piano.sumOf { it.importo }
    val totaleCapitale = piano.sumOf { it.quotaCapitale }
    val totaleInteressi = piano.sumOf { it.quotaInteressi }
    val totaleSpese = piano.sumOf { it.spese }
    val taeg = remember(posizione) { Ammortamento.taeg(posizione) }

    val contesto = LocalContext.current
    val ambito = rememberCoroutineScope()
    val esporta = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            ambito.launch(Dispatchers.IO) {
                runCatching {
                    contesto.contentResolver.openOutputStream(uri, "wt")?.use {
                        it.write(Csv.piano(piano).toByteArray())
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onChiudi,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        // La finestra del dialogo ha le proprie barre di sistema: le icone seguono il tema.
        val vista = LocalView.current
        val temaChiaro = MaterialTheme.colorScheme.background.luminance() > 0.5f
        SideEffect {
            (vista.parent as? DialogWindowProvider)?.window?.let { finestra ->
                val barre = WindowCompat.getInsetsController(finestra, vista)
                barre.isAppearanceLightStatusBars = temaChiaro
                barre.isAppearanceLightNavigationBars = temaChiaro
            }
        }
        Scaffold(
            modifier = Modifier.fillMaxSize().testTag("piano-ammortamento"),
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.piano_stimato)) },
                    actions = {
                        TextButton(onClick = { esporta.launch("piano-ammortamento.csv") }) { Text(stringResource(R.string.csv)) }
                    },
                    navigationIcon = {
                        IconButton(onClick = onChiudi) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.chiudi))
                        }
                    },
                )
            },
        ) { padding ->
            Column(Modifier.padding(padding).padding(horizontal = 8.dp)) {
                Text(
                    stringResource(R.string.piano_nota),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
                RigaTabella(
                    celle = listOf(
                        stringResource(R.string.colonna_numero),
                        stringResource(R.string.colonna_scadenza),
                        stringResource(R.string.colonna_rata),
                        stringResource(R.string.colonna_capitale),
                        stringResource(R.string.colonna_interessi),
                        stringResource(R.string.colonna_residuo),
                    ),
                    modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer),
                    grassetto = true,
                )
                LazyColumn(Modifier.weight(1f)) {
                    itemsIndexed(piano, key = { _, r -> r.numero }) { indice, r ->
                        RigaTabella(
                            celle = listOf(
                                r.numero.toString(),
                                Formato.dataBreve(r.scadenza),
                                Formato.cifra(r.importo),
                                Formato.cifra(r.quotaCapitale),
                                Formato.cifra(r.quotaInteressi),
                                Formato.cifra(r.residuoDopo),
                            ),
                            modifier = if (indice % 2 == 1) {
                                Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                            } else {
                                Modifier
                            },
                        )
                    }
                }
                HorizontalDivider()
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(
                        stringResource(R.string.totale_rate, Formato.euro(totaleRate)),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        stringResource(
                            R.string.capitale_interessi,
                            Formato.euro(totaleCapitale),
                            Formato.euro(totaleInteressi),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (totaleSpese > 0) {
                        Text(
                            stringResource(R.string.spese_sulle_rate, Formato.euro(totaleSpese)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (taeg != null) {
                        Text(
                            stringResource(R.string.taeg_valore, Formato.percentuale(taeg)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RigaTabella(celle: List<String>, modifier: Modifier = Modifier, grassetto: Boolean = false) {
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
        celle.forEachIndexed { indice, testo ->
            Text(
                testo,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (grassetto) FontWeight.Bold else FontWeight.Normal,
                textAlign = if (indice >= 2) TextAlign.End else TextAlign.Start,
                maxLines = 1,
                modifier = Modifier.weight(Pesi[indice]),
            )
        }
    }
}
