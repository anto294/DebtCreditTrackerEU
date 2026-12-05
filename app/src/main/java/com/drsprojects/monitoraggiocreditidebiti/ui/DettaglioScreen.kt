package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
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
    val p = posizione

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
            val pagamentiQui = pagamenti.filter { it.posizioneId == p.id }
            val pagatiPerNumero = pagamentiQui.associateBy { it.numeroRata }
            val piano = remember(p) { Ammortamento.piano(p) }
            val oggi by vm.oggi.collectAsState()
            val riepilogo = Ammortamento.riepilogo(p, pagamentiQui, oggi)

            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { RiepilogoDettaglio(p, riepilogo) }
                item {
                    Text(
                        "Piano di ammortamento",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(piano, key = { it.numero }) { rata ->
                    RigaRata(
                        rata = rata,
                        pagamento = pagatiPerNumero[rata.numero],
                        oggi = oggi,
                        onToggle = { pagata -> vm.impostaPagata(p, rata, pagata) },
                        onRegistra = { rataDaRegistrare = rata },
                    )
                }
            }
        }
    }

    val rata = rataDaRegistrare
    if (rata != null && p != null) {
        RegistraPagamentoDialog(
            rata = rata,
            pagamento = pagamentiQuiPer(pagamenti, p.id)[rata.numero],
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

private fun pagamentiQuiPer(pagamenti: List<Pagamento>, posizioneId: Long): Map<Int, Pagamento> =
    pagamenti.filter { it.posizioneId == posizioneId }.associateBy { it.numeroRata }

@Composable
private fun RiepilogoDettaglio(p: Posizione, r: RiepilogoPosizione) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                if (p.tipo == TipoPosizione.DEBITO) "Debito" else "Credito",
                style = MaterialTheme.typography.labelLarge,
            )
            Text(p.controparte, style = MaterialTheme.typography.bodyLarge)
            Riga("Capitale", Formato.euro(p.capitale))
            Riga("TAN", "${Formato.numeroInput(p.tassoAnnuo)} %")
            Riga("Durata", "${p.durataMesi} mesi")
            Riga("Data erogazione", Formato.data(p.dataInizio))
            Riga("Rata mensile", Formato.euro(r.rataMensile))
            Riga("Interessi totali", Formato.euro(r.interessiTotali))
            Riga("Residuo", Formato.euro(r.residuo))
            Riga("Categoria", p.categoria.etichetta)
            Riga("Registrazione automatica", if (p.pagamentoAutomatico) "Sì" else "No")
            if (p.note.isNotBlank()) {
                Text(p.note, style = MaterialTheme.typography.bodySmall)
            }
            LinearProgressIndicator(
                progress = { if (r.totale == 0) 0f else r.pagate.toFloat() / r.totale },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
            Text("${r.pagate} di ${r.totale} rate pagate", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Riga(etichetta: String, valore: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etichetta, style = MaterialTheme.typography.bodyMedium)
        Text(valore, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RigaRata(
    rata: Rata,
    pagamento: Pagamento?,
    oggi: LocalDate,
    onToggle: (Boolean) -> Unit,
    onRegistra: () -> Unit,
) {
    val saldata = pagamento != null && !pagamento.parziale
    val scaduta = !saldata && rata.scadenza.isBefore(oggi)
    Card(
        Modifier.fillMaxWidth().testTag("rata-${rata.numero}"),
        colors = if (scaduta) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Row(
            Modifier.clickable(onClick = onRegistra).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Rata ${rata.numero} · ${Formato.data(rata.scadenza)}",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "Capitale ${Formato.euro(rata.quotaCapitale)} · Interessi ${Formato.euro(rata.quotaInteressi)}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "Residuo dopo la rata: ${Formato.euro(rata.residuoDopo)}",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (pagamento != null) {
                    val stato = if (pagamento.parziale) "Acconto" else "Pagata"
                    Text(
                        "$stato il ${Formato.data(pagamento.dataPagamento)} · ${Formato.euro(pagamento.importo)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (scaduta) {
                    Text(
                        "Scaduta",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Text(Formato.euro(rata.importo), style = MaterialTheme.typography.bodyLarge)
            Checkbox(
                checked = saldata,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("check-${rata.numero}"),
            )
        }
    }
}

/**
 * Finestra per registrare una rata con importo e data scelti.
 * Se la rata è già pagata mostra anche la possibilità di rimuovere il pagamento.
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
    var data by remember {
        mutableStateOf(Formato.data(pagamento?.dataPagamento ?: LocalDate.now()))
    }
    val importoNum = Formato.parseImporto(importo)
    val dataNum = Formato.parseData(data)
    val valido = importoNum != null && importoNum > 0 && dataNum != null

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
                OutlinedTextField(
                    value = data,
                    onValueChange = { data = it },
                    label = { Text("Data pagamento (gg/mm/aaaa)") },
                    singleLine = true,
                    isError = data.isNotBlank() && dataNum == null,
                    modifier = Modifier.fillMaxWidth().testTag("data"),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valido,
                onClick = { if (importoNum != null && dataNum != null) onConferma(importoNum, dataNum) },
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
