package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Analisi
import com.drsprojects.monitoraggiocreditidebiti.domain.Panoramica
import com.drsprojects.monitoraggiocreditidebiti.domain.Scadenza
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanoramicaScreen(
    posizioni: List<Posizione>,
    pagamenti: List<Pagamento>,
    oggi: LocalDate,
    onApri: (Long) -> Unit,
    onIndietro: () -> Unit,
) {
    val panoramica = remember(posizioni, pagamenti, oggi) { Analisi.panoramica(posizioni, pagamenti, oggi) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.panoramica)) },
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
            item { Saldo(panoramica) }
            item { Confronto(panoramica) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Riquadro(stringResource(R.string.pagare_nel_mese), panoramica.daPagareNelMese, Modifier.weight(1f))
                    Riquadro(stringResource(R.string.incassare_nel_mese), panoramica.daIncassareNelMese, Modifier.weight(1f))
                }
            }
            item { Text(stringResource(R.string.prossime_scadenze), style = MaterialTheme.typography.titleMedium) }
            if (panoramica.prossime.isEmpty()) {
                item { Text(stringResource(R.string.nessuna_aperta)) }
            }
            items(panoramica.prossime, key = { "${it.posizione.id}-${it.rata.numero}" }) { s ->
                VoceScadenza(s, oggi, onClick = { onApri(s.posizione.id) })
            }
        }
    }
}

@Composable
private fun Saldo(p: Panoramica) {
    val colori = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(listOf(colori.primary, colori.tertiary)))
            .padding(20.dp),
    ) {
        Text(stringResource(R.string.saldo_netto), style = MaterialTheme.typography.labelLarge, color = colori.onPrimary)
        Text(Formato.euro(p.saldo), style = MaterialTheme.typography.displaySmall, color = colori.onPrimary)
    }
}

/** Barre proporzionali di debiti e crediti residui. */
@Composable
private fun Confronto(p: Panoramica) {
    val massimo = maxOf(p.debitiResidui, p.creditiResidui, 1.0)
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Barra(stringResource(R.string.debiti), p.debitiResidui, (p.debitiResidui / massimo).toFloat(), MaterialTheme.colorScheme.error)
            Barra(stringResource(R.string.crediti), p.creditiResidui, (p.creditiResidui / massimo).toFloat(), MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun Barra(nome: String, valore: Double, frazione: Float, colore: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(nome, style = MaterialTheme.typography.bodyMedium)
            Text(Formato.euro(valore), style = MaterialTheme.typography.titleSmall)
        }
        Box(
            Modifier.fillMaxWidth().height(10.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(Modifier.fillMaxWidth(frazione).height(10.dp).clip(CircleShape).background(colore))
        }
    }
}

@Composable
private fun Riquadro(titolo: String, valore: Double, modifier: Modifier) {
    Card(
        modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titolo, style = MaterialTheme.typography.bodySmall, minLines = 2)
            Text(Formato.euro(valore), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun VoceScadenza(s: Scadenza, oggi: LocalDate, onClick: () -> Unit) {
    val scaduta = s.rata.scadenza.isBefore(oggi)
    val debito = s.posizione.tipo == TipoPosizione.DEBITO
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (scaduta) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(s.posizione.categoria.icona(), contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(s.posizione.nome, style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(
                        if (debito) R.string.da_pagare_il else R.string.da_incassare_il,
                        Formato.data(s.rata.scadenza),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(Formato.euro(s.rata.importo), style = MaterialTheme.typography.titleMedium)
        }
    }
}
