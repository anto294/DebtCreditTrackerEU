package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import java.time.LocalDate

/** Debiti e crediti archiviati: da qui si ripristinano o si eliminano. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchivioScreen(
    posizioni: List<Posizione>,
    pagamenti: List<Pagamento>,
    oggi: LocalDate,
    onApri: (Long) -> Unit,
    onRipristina: (Posizione) -> Unit,
    onElimina: (Posizione) -> Unit,
    onIndietro: () -> Unit,
) {
    var daEliminare by remember { mutableStateOf<Posizione?>(null) }
    val archiviate = posizioni.filter { it.archiviata }
    val pagamentiPer = pagamenti.groupBy { it.posizioneId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.archivio)) },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.indietro))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (archiviate.isEmpty()) {
                item { Text(stringResource(R.string.archivio_vuoto), Modifier.padding(8.dp)) }
            }
            items(archiviate, key = { it.id }) { p ->
                val riepilogo = Ammortamento.riepilogo(p, pagamentiPer[p.id].orEmpty(), oggi)
                Card(
                    onClick = { onApri(p.id) },
                    modifier = Modifier.fillMaxWidth().testTag("archiviata-${p.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(p.categoria.icona(), contentDescription = null)
                            Column(Modifier.weight(1f)) {
                                Text(p.nome, style = MaterialTheme.typography.titleMedium)
                                val tipo = if (p.tipo == TipoPosizione.DEBITO) R.string.debito else R.string.credito
                                Text(
                                    "${stringResource(tipo)} · ${p.controparte}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Text(Formato.euro(riepilogo.residuo), style = MaterialTheme.typography.titleMedium)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(
                                onClick = { daEliminare = p },
                                modifier = Modifier.testTag("elimina-${p.id}"),
                            ) {
                                Text(stringResource(R.string.elimina), color = MaterialTheme.colorScheme.error)
                            }
                            FilledTonalButton(
                                onClick = { onRipristina(p) },
                                modifier = Modifier.testTag("ripristina-${p.id}"),
                            ) {
                                Text(stringResource(R.string.ripristina_breve))
                            }
                        }
                    }
                }
            }
        }
    }

    daEliminare?.let { p ->
        ConfermaEliminazione(
            nome = p.nome,
            onConferma = {
                daEliminare = null
                onElimina(p)
            },
            onAnnulla = { daEliminare = null },
        )
    }
}
