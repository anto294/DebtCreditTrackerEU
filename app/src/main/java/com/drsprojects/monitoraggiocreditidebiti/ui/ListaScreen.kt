package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import com.drsprojects.monitoraggiocreditidebiti.R

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.saveable.rememberSaveable
import com.drsprojects.monitoraggiocreditidebiti.data.CategoriaPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Analisi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
    oggi: LocalDate,
    onApri: (Long) -> Unit,
    onNuova: () -> Unit,
    onCambiaTipo: (TipoPosizione) -> Unit,
    onImpostazioni: () -> Unit,
    onPanoramica: () -> Unit,
    onArchivio: () -> Unit,
) {
    var testo by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf<CategoriaPosizione?>(null) }
    var mostraChiuse by rememberSaveable { mutableStateOf(false) }
    val delTipo = posizioni.filter { it.tipo == tipo && !it.archiviata }
    val pagamentiPer = pagamenti.groupBy { it.posizioneId }
    val riepiloghi = delTipo.associateWith { Ammortamento.riepilogo(it, pagamentiPer[it.id].orEmpty(), oggi) }
    val aperte = riepiloghi.values.filter { !it.chiusa }
    val numeroChiuse = delTipo.size - aperte.size
    val voci = Analisi.filtra(delTipo, testo, categoria)
        .filter { riepiloghi.getValue(it).chiusa == mostraChiuse }
    val residuoTotale = aperte.sumOf { it.residuo }
    val rateMensili = aperte.sumOf { it.rataMensile }
    val scadute = aperte.sumOf { it.rateScadute }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.titolo_lista), style = MaterialTheme.typography.titleLarge) },
                actions = {
                    MenuPrincipale(onPanoramica, onArchivio, onImpostazioni)
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNuova) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.nuova_posizione))
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SelettoreTipo(tipo = tipo, onCambiaTipo = onCambiaTipo)
            }
            item {
                RiepilogoHero(
                    tipo = tipo,
                    residuo = residuoTotale,
                    rateMensili = rateMensili,
                    scadute = scadute,
                    posizioniAperte = aperte.size,
                )
            }
            if (delTipo.isNotEmpty()) {
                item {
                    Filtri(
                        testo = testo,
                        onTesto = { testo = it },
                        categorie = delTipo.map { it.categoria }.distinct(),
                        categoria = categoria,
                        onCategoria = { categoria = it },
                        mostraChiuse = mostraChiuse,
                        onChiuse = { mostraChiuse = it },
                        numeroChiuse = numeroChiuse,
                    )
                }
            }
            if (delTipo.isEmpty()) {
                item { NessunaPosizione(tipo) }
            } else if (voci.isEmpty()) {
                item { Text(stringResource(R.string.nessun_risultato), Modifier.padding(16.dp)) }
            }
            items(voci, key = { it.id }) { p ->
                PosizioneCard(p, riepiloghi.getValue(p), onClick = { onApri(p.id) })
            }
        }
    }
}

/** Menu a tre puntini nella barra in alto. */
@Composable
private fun MenuPrincipale(onPanoramica: () -> Unit, onArchivio: () -> Unit, onImpostazioni: () -> Unit) {
    var aperto by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { aperto = true }, modifier = Modifier.testTag("menu")) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu))
        }
        DropdownMenu(expanded = aperto, onDismissRequest = { aperto = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.panoramica)) },
                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                onClick = {
                    aperto = false
                    onPanoramica()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.archivio)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_archivia), contentDescription = null) },
                onClick = {
                    aperto = false
                    onArchivio()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.impostazioni)) },
                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                onClick = {
                    aperto = false
                    onImpostazioni()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelettoreTipo(tipo: TipoPosizione, onCambiaTipo: (TipoPosizione) -> Unit) {
    val opzioni = TipoPosizione.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        opzioni.forEachIndexed { indice, t ->
            SegmentedButton(
                selected = t == tipo,
                onClick = { onCambiaTipo(t) },
                shape = SegmentedButtonDefaults.itemShape(indice, opzioni.size),
                label = { Text(stringResource(if (t == TipoPosizione.DEBITO) R.string.debiti else R.string.crediti)) },
            )
        }
    }
}

@Composable
private fun RiepilogoHero(
    tipo: TipoPosizione,
    residuo: Double,
    rateMensili: Double,
    scadute: Int,
    posizioniAperte: Int,
) {
    val colori = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(listOf(colori.primary, colori.tertiary)))
            .padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(if (tipo == TipoPosizione.DEBITO) R.string.debiti_residui else R.string.crediti_residui),
                style = MaterialTheme.typography.labelLarge,
                color = colori.onPrimary.copy(alpha = 0.85f),
            )
            Text(
                Formato.euro(residuo),
                style = MaterialTheme.typography.displaySmall,
                color = colori.onPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pillola(
                    icona = Icons.Default.DateRange,
                    testo = stringResource(R.string.al_mese, Formato.euro(rateMensili)),
                )
                Pillola(
                    icona = Icons.Default.Warning,
                    testo = if (scadute > 0) testoScadute(scadute) else testoAperte(posizioniAperte),
                )
            }
        }
    }
}

@Composable
private fun Pillola(icona: androidx.compose.ui.graphics.vector.ImageVector, testo: String) {
    val colori = MaterialTheme.colorScheme
    Surface(
        color = colori.onPrimary.copy(alpha = 0.18f),
        shape = CircleShape,
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icona, contentDescription = null, tint = colori.onPrimary, modifier = Modifier.size(16.dp))
            Text(testo, style = MaterialTheme.typography.labelLarge, color = colori.onPrimary)
        }
    }
}

@Composable
private fun PosizioneCard(p: Posizione, r: RiepilogoPosizione, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Icon(
                        p.categoria.icona(),
                        contentDescription = stringResource(p.categoria.testo),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(p.nome, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${stringResource(p.categoria.testo)} · ${p.controparte}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        Formato.euro(r.residuo),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(R.string.rata_importo, Formato.euro(r.rataMensile)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            LinearProgressIndicator(
                progress = { if (r.totale == 0) 0f else r.pagate.toFloat() / r.totale },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    stringResource(R.string.rate_pagate, r.pagate, r.totale),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (r.rateScadute > 0) {
                    Text(
                        testoScadute(r.rateScadute),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    r.prossimaRata?.let {
                        Text(
                            stringResource(R.string.prossima_il, Formato.data(it.scadenza)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Ricerca, filtro per categoria e archivio delle posizioni chiuse. */
@Composable
private fun Filtri(
    testo: String,
    onTesto: (String) -> Unit,
    categorie: List<CategoriaPosizione>,
    categoria: CategoriaPosizione?,
    onCategoria: (CategoriaPosizione?) -> Unit,
    mostraChiuse: Boolean,
    onChiuse: (Boolean) -> Unit,
    numeroChiuse: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = testo,
            onValueChange = onTesto,
            placeholder = { Text(stringResource(R.string.cerca)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().testTag("cerca"),
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (numeroChiuse > 0 || mostraChiuse) {
                FilterChip(
                    selected = mostraChiuse,
                    onClick = { onChiuse(!mostraChiuse) },
                    label = { Text(stringResource(R.string.chiuse, numeroChiuse)) },
                    modifier = Modifier.testTag("chiuse"),
                )
            }
            if (categorie.size > 1 || categoria != null) {
                categorie.forEach { c ->
                    FilterChip(
                        selected = categoria == c,
                        onClick = { onCategoria(if (categoria == c) null else c) },
                        label = { Text(stringResource(c.testo)) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun testoScadute(n: Int): String = pluralStringResource(R.plurals.scadute, n, n)

@Composable
internal fun testoAperte(n: Int): String = pluralStringResource(R.plurals.aperte, n, n)

@Composable
private fun NessunaPosizione(tipo: TipoPosizione) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(if (tipo == TipoPosizione.DEBITO) R.string.nessun_debito else R.string.nessun_credito),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.premi_piu),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
