package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.data.CategoriaPosizione
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import com.drsprojects.monitoraggiocreditidebiti.domain.Durata
import com.drsprojects.monitoraggiocreditidebiti.domain.UnitaDurata
import kotlinx.coroutines.flow.flowOf
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScreen(
    tipo: TipoPosizione,
    id: Long,
    vm: MonitoraggioViewModel,
    onFatto: () -> Unit,
) {
    val esistente by remember(id) {
        if (id == 0L) flowOf<Posizione?>(null) else vm.osservaPosizione(id)
    }.collectAsState(initial = null)

    if (id != 0L && esistente == null) {
        Scaffold(topBar = { TopAppBar(title = { Text("Caricamento…") }) }) { padding ->
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    } else {
        FormContenuto(
            tipo = tipo,
            esistente = esistente,
            onSalva = { posizione -> vm.salva(posizione, onFatto) },
            onIndietro = onFatto,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormContenuto(
    tipo: TipoPosizione,
    esistente: Posizione?,
    onSalva: (Posizione) -> Unit,
    onIndietro: () -> Unit,
) {
    val isDebito = tipo == TipoPosizione.DEBITO
    val durataIniziale = esistente?.let { Durata.daMesi(it.durataMesi) }
    var nome by rememberSaveable { mutableStateOf(esistente?.nome ?: "") }
    var controparte by rememberSaveable { mutableStateOf(esistente?.controparte ?: "") }
    var categoria by rememberSaveable { mutableStateOf(esistente?.categoria ?: CategoriaPosizione.ALTRO) }
    var capitale by rememberSaveable {
        mutableStateOf(esistente?.let { Formato.importoInput(it.capitale) } ?: "")
    }
    var tasso by rememberSaveable {
        mutableStateOf(esistente?.let { Formato.numeroInput(it.tassoAnnuo) } ?: "")
    }
    var durata by rememberSaveable { mutableStateOf(durataIniziale?.first?.toString() ?: "") }
    var unita by rememberSaveable { mutableStateOf(durataIniziale?.second ?: UnitaDurata.ANNI) }
    // Data memorizzata come epochDay (Long) per poter essere salvata nel bundle.
    var dataErogazione by rememberSaveable {
        mutableStateOf(esistente?.dataInizio?.toEpochDay() ?: LocalDate.now().toEpochDay())
    }
    var mostraCalendario by rememberSaveable { mutableStateOf(false) }
    var mostraPiano by rememberSaveable { mutableStateOf(false) }
    // Impedisce che un doppio tocco su Salva crei due posizioni.
    var salvataggioInCorso by remember { mutableStateOf(false) }
    var note by rememberSaveable { mutableStateOf(esistente?.note ?: "") }
    var automatico by rememberSaveable { mutableStateOf(esistente?.pagamentoAutomatico ?: false) }

    val capitaleNum = Formato.parseImporto(capitale)
    val tassoNum = Formato.parseTasso(tasso)
    val durataNum = durata.trim().toIntOrNull()?.takeIf { it > 0 }
    val durataMesi = durataNum?.let { Durata.mesiValidi(it, unita) }
    val data = LocalDate.ofEpochDay(dataErogazione)

    val valido = nome.isNotBlank() &&
        capitaleNum != null && capitaleNum > 0 &&
        tassoNum != null && tassoNum >= 0 &&
        durataMesi != null

    // Campi obbligatori per calcolare il piano: il pulsante Salva si attiva solo quando sono completi.
    val mancanti = buildList {
        if (nome.isBlank()) add("Nome")
        if (capitaleNum == null || capitaleNum <= 0) add("Importo")
        if (tassoNum == null || tassoNum < 0) add("TAN")
        if (durataMesi == null) add("Durata")
    }

    val anteprimaRata = if (capitaleNum != null && tassoNum != null && durataMesi != null && capitaleNum > 0) {
        Ammortamento.rataMensile(capitaleNum, tassoNum, durataMesi)
    } else {
        null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            esistente != null -> "Modifica"
                            isDebito -> "Nuovo debito"
                            else -> "Nuovo credito"
                        },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "* campi obbligatori",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Sezione("Dettagli") {
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text("Nome (es. Mutuo casa) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                SelettoreCategoria(categoria = categoria, onScegli = { categoria = it })
                CampoControparte(
                    valore = controparte,
                    onValoreChange = { controparte = it },
                    label = if (isDebito) "Banca, finanziaria o persona" else "Debitore (persona o azienda)",
                    suggerimentiAttivi = isDebito,
                )
            }

            Sezione("Condizioni economiche") {
                OutlinedTextField(
                    value = capitale,
                    onValueChange = { capitale = it },
                    label = { Text(if (isDebito) "Importo finanziato (€) *" else "Importo prestato (€) *") },
                    singleLine = true,
                    isError = capitale.isNotBlank() && capitaleNum == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tasso,
                    onValueChange = { tasso = it },
                    label = { Text("TAN annuo (%) *") },
                    singleLine = true,
                    isError = tasso.isNotBlank() && tassoNum == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = durata,
                        onValueChange = { durata = it },
                        label = { Text("Durata *") },
                        singleLine = true,
                        isError = durata.isNotBlank() && durataMesi == null,
                        supportingText = {
                            if (durataMesi != null) {
                                Text("$durataMesi mesi in totale")
                            } else if (durata.isNotBlank()) {
                                Text("Massimo ${Durata.MASSIMO_MESI} mesi (50 anni)")
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("durata"),
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                        UnitaDurata.entries.forEachIndexed { indice, u ->
                            SegmentedButton(
                                selected = unita == u,
                                onClick = { unita = u },
                                shape = SegmentedButtonDefaults.itemShape(indice, UnitaDurata.entries.size),
                                modifier = Modifier.testTag("unita-${u.name}"),
                                label = { Text(u.etichetta) },
                            )
                        }
                    }
                }
                AnteprimaRata(anteprimaRata, durataMesi, onInfo = { mostraPiano = true })
            }

            Sezione("Date e note") {
                Box(Modifier.fillMaxWidth().testTag("data-erogazione")) {
                    OutlinedTextField(
                        value = Formato.data(data),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Data erogazione *") },
                        trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // Area sopra il campo che apre il calendario.
                    Box(Modifier.matchParentSize().clickable { mostraCalendario = true })
                }
                val pregresse = if (esistente == null && durataMesi != null) {
                    Ammortamento.numeroScadute(data, durataMesi, LocalDate.now())
                } else {
                    0
                }
                if (pregresse > 0) {
                    val verbo = if (isDebito) "pagat" else "incassat"
                    Text(
                        if (pregresse == 1) {
                            "1 rata già scaduta sarà segnata come ${verbo}a."
                        } else {
                            "$pregresse rate già scadute saranno segnate come ${verbo}e."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Sezione("Automazione") {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Registra rate automaticamente", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Alla scadenza, ogni rata viene segnata come pagata.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = automatico,
                        onCheckedChange = { automatico = it },
                        modifier = Modifier.testTag("automatico"),
                    )
                }
            }

            if (mancanti.isNotEmpty()) {
                Text(
                    "Da completare: ${mancanti.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = {
                    if (valido && !salvataggioInCorso) {
                        salvataggioInCorso = true
                        onSalva(
                            Posizione(
                                id = esistente?.id ?: 0L,
                                tipo = tipo,
                                nome = nome.trim(),
                                controparte = controparte.trim(),
                                capitale = capitaleNum!!,
                                tassoAnnuo = tassoNum!!,
                                durataMesi = durataMesi!!,
                                dataInizio = data,
                                note = note.trim(),
                                pagamentoAutomatico = automatico,
                                categoria = categoria,
                            ),
                        )
                    }
                },
                enabled = valido && !salvataggioInCorso,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Salva")
            }
        }
    }

    if (mostraPiano && anteprimaRata != null && capitaleNum != null && tassoNum != null && durataMesi != null) {
        PianoAmmortamentoDialog(
            posizione = Posizione(
                tipo = tipo,
                nome = nome,
                controparte = controparte,
                capitale = capitaleNum,
                tassoAnnuo = tassoNum,
                durataMesi = durataMesi,
                dataInizio = data,
            ),
            onChiudi = { mostraPiano = false },
        )
    }

    if (mostraCalendario) {
        val statoCalendario = rememberDatePickerState(
            initialSelectedDateMillis = data.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { mostraCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    statoCalendario.selectedDateMillis?.let { millis ->
                        dataErogazione = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                            .toEpochDay()
                    }
                    mostraCalendario = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { mostraCalendario = false }) { Text("Annulla") }
            },
        ) {
            DatePicker(state = statoCalendario)
        }
    }
}

/** Sezione del form: titolo colorato dentro una card arrotondata. */
@Composable
private fun Sezione(titolo: String, contenuto: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                titolo,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            contenuto()
        }
    }
}

/** Riepilogo della rata stimata, mostrato dentro la sezione Condizioni. */
@Composable
private fun AnteprimaRata(rata: Double?, durataMesi: Int?, onInfo: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (rata != null && durataMesi != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Rata mensile stimata: ${Formato.euro(rata)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onInfo, modifier = Modifier.testTag("info-piano")) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "Piano di ammortamento stimato",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Text(
                    "Totale rate: ${Formato.euro(rata * durataMesi)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            } else {
                Text(
                    "Compila importo, TAN e durata per vedere la rata.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                "Ammortamento alla francese (rata costante). Spese e TAEG non inclusi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
