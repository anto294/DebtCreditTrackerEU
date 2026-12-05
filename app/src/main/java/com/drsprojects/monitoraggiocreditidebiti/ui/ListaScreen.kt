package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.IconButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import com.drsprojects.monitoraggiocreditidebiti.domain.RiepilogoPosizione
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaScreen(
    tipo: TipoPosizione,
    posizioni: List<Posizione>,
    pagamenti: List<Pagamento>,
    onApri: (Long) -> Unit,
    onNuova: () -> Unit,
    onCambiaTipo: (TipoPosizione) -> Unit,
    onImpostazioni: () -> Unit,
) {
    val oggi = LocalDate.now()
    val voci = posizioni.filter { it.tipo == tipo }
    val pagamentiPer = pagamenti.groupBy { it.posizioneId }
    val riepiloghi = voci.associateWith { Ammortamento.riepilogo(it, pagamentiPer[it.id].orEmpty(), oggi) }
    val aperte = riepiloghi.values.filter { it.pagate < it.totale }
    val residuoTotale = aperte.sumOf { it.residuo }
    val rateMensili = aperte.sumOf { it.rataMensile }
    val scadute = aperte.sumOf { it.rateScadute }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Monitoraggio Crediti Debiti") },
                actions = {
                    IconButton(onClick = onImpostazioni) {
                        Icon(Icons.Default.Settings, contentDescription = "Impostazioni")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNuova) {
                Icon(Icons.Default.Add, contentDescription = "Nuova posizione")
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = tipo.ordinal) {
                TipoPosizione.entries.forEach { t ->
                    Tab(
                        selected = t == tipo,
                        onClick = { onCambiaTipo(t) },
                        text = { Text(if (t == TipoPosizione.DEBITO) "Debiti" else "Crediti") },
                    )
                }
            }

            Card(
                Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (tipo == TipoPosizione.DEBITO) "Debiti residui" else "Crediti residui",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(Formato.euro(residuoTotale), style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Rate mensili: ${Formato.euro(rateMensili)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (scadute > 0) {
                        Text(
                            "Rate scadute: $scadute",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            if (voci.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "Nessuna posizione. Premi + per aggiungerne una.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(voci, key = { it.id }) { p ->
                        PosizioneCard(p, riepiloghi.getValue(p), onClick = { onApri(p.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PosizioneCard(p: Posizione, r: RiepilogoPosizione, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(p.categoria.icona(), contentDescription = p.categoria.etichetta, modifier = Modifier.size(24.dp))
                Text(p.nome, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "${p.categoria.etichetta} · ${p.controparte}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "Residuo ${Formato.euro(r.residuo)} · Rata ${Formato.euro(r.rataMensile)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            LinearProgressIndicator(
                progress = { if (r.totale == 0) 0f else r.pagate.toFloat() / r.totale },
                modifier = Modifier.fillMaxWidth(),
            )
            Text("${r.pagate} di ${r.totale} rate pagate", style = MaterialTheme.typography.bodySmall)
            if (r.rateScadute > 0) {
                Text(
                    "${r.rateScadute} rate scadute",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                r.prossimaRata?.let {
                    Text(
                        "Prossima scadenza: ${Formato.data(it.scadenza)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
