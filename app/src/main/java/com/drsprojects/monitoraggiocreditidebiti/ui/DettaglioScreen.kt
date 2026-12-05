package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import com.drsprojects.monitoraggiocreditidebiti.domain.Rata
import com.drsprojects.monitoraggiocreditidebiti.domain.RiepilogoPosizione
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DettaglioScreen(
    id: Long,
    vm: MonitoraggioViewModel,
    pagamenti: List<Pagamento>,
    onIndietro: () -> Unit,
    onModifica: (Posizione) -> Unit,
) {
    val posizione by remember(id) { vm.osservaPosizione(id) }.collectAsState(initial = null)
    var confermaElimina by remember { mutableStateOf(false) }
    var rataDaRegistrare by remember { mutableStateOf<Rata?>(null) }
    var mostraPagate by rememberSaveable { mutableStateOf(false) }
    var mostraPiano by rememberSaveable { mutableStateOf(false) }
    val oggi by vm.oggi.collectAsState()
    val p = posizione
    val pagamentiPerRata = pagamenti.filter { it.posizioneId == id }.associateBy { it.numeroRata }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p?.nome ?: "Dettaglio") },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    if (p != null) {
                        IconButton(onClick = { onModifica(p) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Modifica")
                        }
                        IconButton(onClick = { confermaElimina = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Elimina")
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (p == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val piano = remember(p) { Ammortamento.piano(p) }
            val riepilogo = Ammortamento.riepilogo(p, pagamentiPerRata.values.toList(), oggi)
            // Le pagate dalla più recente, quelle aperte in ordine di scadenza.
            val (pagate, aperte) = piano.partition { pagamentiPerRata[it.numero]?.parziale == false }
            val parole = Parole(p.tipo)

            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { Avanzamento(p, riepilogo) }
                item { DatiPosizione(p, riepilogo, onInfo = { mostraPiano = true }) }
                item { ModifichePiano(p, riepilogo, oggi, onSalva = { vm.salva(it) {} }) }
                item {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        SegmentedButton(
                            selected = !mostraPagate,
                            onClick = { mostraPagate = false },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("vista-aperte"),
                            label = { Text("${parole.daPagare} (${aperte.size})") },
                        )
                        SegmentedButton(
                            selected = mostraPagate,
                            onClick = { mostraPagate = true },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("vista-pagate"),
                            label = { Text("${parole.pagate} (${pagate.size})") },
                        )
                    }
                }

                if (mostraPagate) {
                    if (pagate.isEmpty()) {
                        item { Vuoto("Ancora nessuna rata registrata.") }
                    }
                    items(pagate.asReversed(), key = { it.numero }) { rata ->
                        RigaPagata(
                            rata = rata,
                            pagamento = pagamentiPerRata.getValue(rata.numero),
                            parole = parole,
                            onApri = { rataDaRegistrare = rata },
                        )
                    }
                } else {
                    if (aperte.isEmpty()) {
                        item { Vuoto("Tutto saldato.") }
                    }
                    items(aperte, key = { it.numero }) { rata ->
                        RigaAperta(
                            rata = rata,
                            acconto = pagamentiPerRata[rata.numero],
                            scaduta = rata.scadenza.isBefore(oggi),
                            prossima = rata.numero == aperte.first().numero,
                            parole = parole,
                            onPaga = { vm.impostaPagata(p, rata, true) },
                            onApri = { rataDaRegistrare = rata },
                        )
                    }
                }
            }
        }
    }

    val rata = rataDaRegistrare
    if (rata != null && p != null) {
        RegistraPagamentoDialog(
            rata = rata,
            pagamento = pagamentiPerRata[rata.numero],
            onConferma = { importo, data ->
                vm.registraPagamento(p, rata, importo, data)
                rataDaRegistrare = null
            },
            onRimuovi = {
                vm.annullaPagamento(p, rata)
                rataDaRegistrare = null
            },
            onChiudi = { rataDaRegistrare = null },
        )
    }

    if (mostraPiano && p != null) {
        PianoAmmortamentoDialog(posizione = p, onChiudi = { mostraPiano = false })
    }

    if (confermaElimina && p != null) {
        AlertDialog(
            onDismissRequest = { confermaElimina = false },
            title = { Text("Eliminare \"${p.nome}\"?") },
            text = { Text("Verranno eliminati anche i pagamenti registrati. Operazione non reversibile.") },
            confirmButton = {
                TextButton(onClick = {
                    confermaElimina = false
                    vm.elimina(p, onIndietro)
                }) { Text("Elimina") }
            },
            dismissButton = {
                TextButton(onClick = { confermaElimina = false }) { Text("Annulla") }
            },
        )
    }
}

/** Testi diversi per debiti (si paga) e crediti (si incassa). */
private class Parole(tipo: TipoPosizione) {
    private val debito = tipo == TipoPosizione.DEBITO
    val daPagare = if (debito) "Da pagare" else "Da incassare"
    val pagate = if (debito) "Pagate" else "Incassate"
    val pagataIl = if (debito) "Pagata il" else "Incassata il"
    val azione = if (debito) "Paga" else "Incassa"
}

/** Pannello colorato con anello di avanzamento e residuo. */
@Composable
private fun Avanzamento(p: Posizione, r: RiepilogoPosizione) {
    val colori = MaterialTheme.colorScheme
    val frazione = if (r.totale == 0) 0f else r.pagate.toFloat() / r.totale
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(listOf(colori.primary, colori.tertiary)))
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { frazione },
                modifier = Modifier.size(88.dp),
                color = colori.onPrimary,
                trackColor = colori.onPrimary.copy(alpha = 0.25f),
                strokeWidth = 8.dp,
            )
            Text(
                "${(frazione * 100).toInt()}%",
                style = MaterialTheme.typography.titleLarge,
                color = colori.onPrimary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Residuo", style = MaterialTheme.typography.labelLarge, color = colori.onPrimary)
            Text(Formato.euro(r.residuo), style = MaterialTheme.typography.headlineMedium, color = colori.onPrimary)
            Text(
                "${r.pagate} di ${r.totale} rate · ${p.controparte}",
                style = MaterialTheme.typography.bodyMedium,
                color = colori.onPrimary,
            )
        }
    }
}

@Composable
private fun DatiPosizione(p: Posizione, r: RiepilogoPosizione, onInfo: () -> Unit) {
    var espanso by rememberSaveable { mutableStateOf(false) }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable { espanso = !espanso }.testTag("dati"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Dati", style = MaterialTheme.typography.titleSmall)
                    if (!espanso) {
                        Text(
                            "Rata ${Formato.euro(r.rataMensile)} · TAN ${Formato.numeroInput(p.tassoAnnuo)} %",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onInfo, modifier = Modifier.testTag("info-piano")) {
                    Icon(Icons.Default.Info, contentDescription = "Piano di ammortamento stimato")
                }
                Icon(
                    if (espanso) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (espanso) "Chiudi i dati" else "Mostra i dati",
                )
            }
            if (!espanso) return@Column
            Riga("Categoria", p.categoria.etichetta)
            Riga("Capitale", Formato.euro(p.capitale))
            Riga("TAN", "${Formato.numeroInput(p.tassoAnnuo)} %")
            Riga("Durata", "${p.durataMesi} mesi")
            Riga("Data erogazione", Formato.data(p.dataInizio))
            Riga("Rata mensile", Formato.euro(r.rataMensile))
            Riga("Interessi totali", Formato.euro(r.interessiTotali))
            p.dataPrimaRata?.let { Riga("Prima rata", Formato.data(it)) }
            if (p.speseIniziali > 0) Riga("Spese iniziali", Formato.euro(p.speseIniziali))
            if (p.speseRata > 0) Riga("Spese per rata", Formato.euro(p.speseRata))
            val taeg = remember(p) { Ammortamento.taeg(p) }
            if (taeg != null) Riga("TAEG stimato", Formato.percentuale(taeg))
            Riga("Registrazione automatica", if (p.pagamentoAutomatico) "Sì" else "No")
            if (p.note.isNotBlank()) {
                Text(p.note, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Riga(etichetta: String, valore: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            etichetta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(valore, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Riga compatta di una rata saldata: toccandola si modifica o rimuove il pagamento. */
@Composable
private fun RigaPagata(rata: Rata, pagamento: Pagamento, parole: Parole, onApri: () -> Unit) {
    val colori = MaterialTheme.colorScheme
    Card(
        onClick = onApri,
        modifier = Modifier.fillMaxWidth().testTag("rata-${rata.numero}"),
        colors = CardDefaults.cardColors(containerColor = colori.surfaceContainer),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(colori.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = colori.onPrimary)
            }
            Column(Modifier.weight(1f)) {
                Text("Rata ${rata.numero}", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${parole.pagataIl} ${Formato.data(pagamento.dataPagamento)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colori.onSurfaceVariant,
                )
            }
            Text(
                Formato.euro(pagamento.importo),
                style = MaterialTheme.typography.titleMedium,
                color = colori.primary,
            )
        }
    }
}

/** Rata ancora aperta, con pulsante per saldarla. Toccando la riga si inseriscono importo e data. */
@Composable
private fun RigaAperta(
    rata: Rata,
    acconto: Pagamento?,
    scaduta: Boolean,
    prossima: Boolean,
    parole: Parole,
    onPaga: () -> Unit,
    onApri: () -> Unit,
) {
    val colori = MaterialTheme.colorScheme
    val sfondo = when {
        scaduta -> colori.errorContainer
        prossima -> colori.primaryContainer
        else -> colori.surfaceContainer
    }
    val testo = when {
        scaduta -> colori.onErrorContainer
        prossima -> colori.onPrimaryContainer
        else -> colori.onSurface
    }
    Card(
        onClick = onApri,
        modifier = Modifier.fillMaxWidth().testTag("rata-${rata.numero}"),
        colors = CardDefaults.cardColors(containerColor = sfondo, contentColor = testo),
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val stato = when {
                    scaduta -> " · scaduta"
                    prossima -> " · prossima"
                    else -> ""
                }
                Text("Rata ${rata.numero}$stato", style = MaterialTheme.typography.labelLarge)
                Text(Formato.euro(rata.importo), style = MaterialTheme.typography.titleLarge)
                Text("Scadenza ${Formato.data(rata.scadenza)}", style = MaterialTheme.typography.bodySmall)
                Text(
                    "Capitale ${Formato.euro(rata.quotaCapitale)} · Interessi ${Formato.euro(rata.quotaInteressi)}",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (acconto != null) {
                    Text(
                        "Acconto ${Formato.euro(acconto.importo)} il ${Formato.data(acconto.dataPagamento)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            FilledTonalButton(onClick = onPaga, modifier = Modifier.testTag("check-${rata.numero}")) {
                Text(parole.azione)
            }
        }
    }
}

@Composable
private fun Vuoto(messaggio: String) {
    Text(
        messaggio,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(24.dp),
    )
}

/**
 * Finestra per registrare una rata con importo e data scelti.
 * Se la rata è già registrata mostra anche la possibilità di rimuovere il pagamento.
 */
@Composable
internal fun RegistraPagamentoDialog(
    rata: Rata,
    pagamento: Pagamento?,
    onConferma: (importo: Double, data: LocalDate) -> Unit,
    onRimuovi: () -> Unit,
    onChiudi: () -> Unit,
) {
    var importo by remember { mutableStateOf(Formato.importoInput(pagamento?.importo ?: rata.importo)) }
    var data by remember { mutableStateOf(pagamento?.dataPagamento ?: LocalDate.now()) }
    val importoNum = Formato.parseImporto(importo)
    val valido = importoNum != null && importoNum > 0

    AlertDialog(
        onDismissRequest = onChiudi,
        title = { Text("Rata ${rata.numero} · scadenza ${Formato.data(rata.scadenza)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = importo,
                    onValueChange = { importo = it },
                    label = { Text("Importo pagato (€)") },
                    supportingText = {
                        if (importoNum != null && importoNum > 0 && importoNum < rata.importo) {
                            Text("Acconto: la rata resta aperta.")
                        } else if (importoNum != null && importoNum > rata.importo) {
                            Text("L'eccedenza non ricalcola il piano.")
                        }
                    },
                    singleLine = true,
                    isError = importo.isNotBlank() && importoNum == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("importo"),
                )
                CampoData(data = data, onData = { data = it }, label = "Data pagamento", tag = "data")
            }
        },
        confirmButton = {
            TextButton(
                enabled = valido,
                onClick = { if (importoNum != null) onConferma(importoNum, data) },
                modifier = Modifier.testTag("conferma"),
            ) { Text("Conferma") }
        },
        dismissButton = {
            if (pagamento != null) {
                TextButton(onClick = onRimuovi, modifier = Modifier.testTag("rimuovi")) {
                    Text("Rimuovi pagamento")
                }
            } else {
                TextButton(onClick = onChiudi) { Text("Annulla") }
            }
        },
    )
}
