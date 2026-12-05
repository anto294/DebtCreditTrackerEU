package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import java.time.LocalDate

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
        Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.caricamento)) }) }) { padding ->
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
internal fun FormContenuto(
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
    var speseIniziali by rememberSaveable {
        mutableStateOf(esistente?.speseIniziali?.takeIf { it > 0 }?.let(Formato::importoInput) ?: "")
    }
    var speseRata by rememberSaveable {
        mutableStateOf(esistente?.speseRata?.takeIf { it > 0 }?.let(Formato::importoInput) ?: "")
    }
    // Date memorizzate come epochDay (Long) per poter essere salvate nel bundle.
    var dataErogazione by rememberSaveable {
        mutableStateOf(esistente?.dataInizio?.toEpochDay() ?: LocalDate.now().toEpochDay())
    }
    var primaDiversa by rememberSaveable { mutableStateOf(esistente?.dataPrimaRata != null) }
    var dataPrima by rememberSaveable {
        mutableStateOf(
            esistente?.dataPrimaRata?.toEpochDay()
                ?: LocalDate.ofEpochDay(dataErogazione).plusMonths(1).toEpochDay(),
        )
    }
    var note by rememberSaveable { mutableStateOf(esistente?.note ?: "") }
    var automatico by rememberSaveable { mutableStateOf(esistente?.pagamentoAutomatico ?: false) }
    var mostraPiano by rememberSaveable { mutableStateOf(false) }
    // Impedisce che un doppio tocco su Salva crei due posizioni.
    var salvataggioInCorso by remember { mutableStateOf(false) }

    val capitaleNum = Formato.parseImporto(capitale)?.takeIf { it > 0 }
    val tassoNum = Formato.parseTasso(tasso)
    val durataNum = durata.trim().toIntOrNull()
    val durataMesi = durataNum?.let { Durata.mesiValidi(it, unita) }
    val speseInizialiNum = if (speseIniziali.isBlank()) 0.0 else Formato.parseImporto(speseIniziali)
    val speseRataNum = if (speseRata.isBlank()) 0.0 else Formato.parseImporto(speseRata)
    val data = LocalDate.ofEpochDay(dataErogazione)
    val prima = LocalDate.ofEpochDay(dataPrima)
    val primaValida = !primaDiversa || prima.isAfter(data)

    // Posizione costruita dai campi numerici: serve per anteprima, piano e salvataggio.
    val bozza = if (capitaleNum != null && tassoNum != null && durataMesi != null &&
        speseInizialiNum != null && speseRataNum != null && primaValida
    ) {
        Posizione(
            id = esistente?.id ?: 0L,
            tipo = tipo,
            nome = nome.trim(),
            controparte = controparte.trim(),
            capitale = capitaleNum,
            tassoAnnuo = tassoNum,
            durataMesi = durataMesi,
            dataInizio = data,
            note = note.trim(),
            pagamentoAutomatico = automatico,
            categoria = categoria,
            dataPrimaRata = if (primaDiversa) prima else null,
            speseIniziali = speseInizialiNum,
            speseRata = speseRataNum,
            variazioni = esistente?.variazioni.orEmpty(),
            versamenti = esistente?.versamenti.orEmpty(),
            archiviata = esistente?.archiviata ?: false,
        )
    } else {
        null
    }

    // Il pulsante Salva si attiva solo quando i dati sono completi e validi.
    val mancanti = buildList {
        if (nome.isBlank()) add(R.string.manca_nome)
        if (capitaleNum == null) add(R.string.manca_importo)
        if (tassoNum == null) add(R.string.manca_tan)
        if (durataMesi == null) add(R.string.manca_durata)
        if (speseInizialiNum == null || speseRataNum == null) add(R.string.manca_spese)
        if (!primaValida) add(R.string.manca_prima_rata)
    }
    val valido = mancanti.isEmpty() && bozza != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            when {
                                esistente != null -> R.string.modifica
                                isDebito -> R.string.nuovo_debito
                                else -> R.string.nuovo_credito
                            },
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.indietro))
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
                stringResource(R.string.campi_obbligatori),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Sezione(stringResource(R.string.dettagli)) {
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text(stringResource(R.string.campo_nome)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("nome"),
                )
                SelettoreCategoria(categoria = categoria, onScegli = { categoria = it })
                CampoControparte(
                    valore = controparte,
                    onValoreChange = { controparte = it },
                    label = stringResource(if (isDebito) R.string.controparte_debito else R.string.controparte_credito),
                    suggerimentiAttivi = isDebito,
                )
            }

            Sezione(stringResource(R.string.condizioni)) {
                CampoNumero(
                    valore = capitale,
                    onValore = { capitale = it },
                    label = stringResource(if (isDebito) R.string.importo_debito else R.string.importo_credito),
                    errore = capitale.isNotBlank() && capitaleNum == null,
                    tag = "capitale",
                )
                CampoNumero(
                    valore = tasso,
                    onValore = { tasso = it },
                    label = stringResource(R.string.campo_tan),
                    errore = tasso.isNotBlank() && tassoNum == null,
                    tag = "tan",
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = durata,
                        onValueChange = { durata = it },
                        label = { Text(stringResource(R.string.campo_durata)) },
                        singleLine = true,
                        isError = durata.isNotBlank() && durataMesi == null,
                        supportingText = {
                            if (durataMesi != null) {
                                Text(stringResource(R.string.mesi_totali, durataMesi))
                            } else if (durata.isNotBlank()) {
                                Text(stringResource(R.string.durata_massima, Durata.MASSIMO_MESI))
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
                                label = { Text(stringResource(u.testo)) },
                            )
                        }
                    }
                }
                CampoNumero(
                    valore = speseIniziali,
                    onValore = { speseIniziali = it },
                    label = stringResource(R.string.campo_spese_iniziali),
                    errore = speseInizialiNum == null,
                    tag = "spese-iniziali",
                )
                CampoNumero(
                    valore = speseRata,
                    onValore = { speseRata = it },
                    label = stringResource(R.string.campo_spese_rata),
                    errore = speseRataNum == null,
                    tag = "spese-rata",
                )
                AnteprimaRata(bozza, onInfo = { mostraPiano = true })
            }

            Sezione(stringResource(R.string.date_note)) {
                CampoData(
                    data = data,
                    onData = { dataErogazione = it.toEpochDay() },
                    label = stringResource(R.string.campo_erogazione),
                    tag = "data-erogazione",
                )
                RigaInterruttore(
                    titolo = stringResource(R.string.prima_diversa),
                    descrizione = stringResource(R.string.prima_diversa_descrizione),
                    attivo = primaDiversa,
                    onCambia = { primaDiversa = it },
                    tag = "prima-diversa",
                )
                if (primaDiversa) {
                    CampoData(
                        data = prima,
                        onData = { dataPrima = it.toEpochDay() },
                        label = stringResource(R.string.campo_prima_rata),
                        tag = "data-prima-rata",
                    )
                    if (!primaValida) {
                        Text(
                            stringResource(R.string.prima_rata_errore),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                val pregresse = if (esistente == null && bozza != null) {
                    Ammortamento.numeroScadute(bozza, LocalDate.now())
                } else {
                    0
                }
                if (pregresse > 0) {
                    Text(
                        pluralStringResource(
                            if (isDebito) R.plurals.pregresse_pagate else R.plurals.pregresse_incassate,
                            pregresse,
                            pregresse,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.note)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Sezione(stringResource(R.string.automazione)) {
                RigaInterruttore(
                    titolo = stringResource(R.string.registra_automaticamente),
                    descrizione = stringResource(R.string.registra_automaticamente_descrizione),
                    attivo = automatico,
                    onCambia = { automatico = it },
                    tag = "automatico",
                )
            }

            if (mancanti.isNotEmpty()) {
                Text(
                    stringResource(R.string.da_completare, mancanti.map { stringResource(it) }.joinToString(", ")),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = {
                    if (valido && !salvataggioInCorso) {
                        salvataggioInCorso = true
                        onSalva(bozza!!)
                    }
                },
                enabled = valido && !salvataggioInCorso,
                modifier = Modifier.fillMaxWidth().testTag("salva"),
            ) {
                Text(stringResource(R.string.salva))
            }
        }
    }

    if (mostraPiano && bozza != null) {
        PianoAmmortamentoDialog(posizione = bozza, onChiudi = { mostraPiano = false })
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

@Composable
private fun CampoNumero(valore: String, onValore: (String) -> Unit, label: String, errore: Boolean, tag: String) {
    OutlinedTextField(
        value = valore,
        onValueChange = onValore,
        label = { Text(label) },
        singleLine = true,
        isError = errore,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

@Composable
private fun RigaInterruttore(
    titolo: String,
    descrizione: String,
    attivo: Boolean,
    onCambia: (Boolean) -> Unit,
    tag: String,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titolo, style = MaterialTheme.typography.bodyLarge)
            Text(
                descrizione,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = attivo, onCheckedChange = onCambia, modifier = Modifier.testTag(tag))
    }
}

/** Riepilogo della rata stimata, mostrato dentro la sezione Condizioni. */
@Composable
private fun AnteprimaRata(bozza: Posizione?, onInfo: () -> Unit) {
    val piano = remember(bozza) { bozza?.let(Ammortamento::piano).orEmpty() }
    val taeg = remember(bozza) { bozza?.let(Ammortamento::taeg) }
    val colore = MaterialTheme.colorScheme.onPrimaryContainer
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (piano.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.rata_stimata, Formato.euro(piano.first().importo)),
                        style = MaterialTheme.typography.titleSmall,
                        color = colore,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onInfo, modifier = Modifier.testTag("info-piano")) {
                        Icon(Icons.Default.Info, contentDescription = stringResource(R.string.info_piano), tint = colore)
                    }
                }
                Text(
                    stringResource(R.string.totale_rate, Formato.euro(piano.sumOf { it.importo })),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colore,
                )
                if (taeg != null) {
                    Text(
                        stringResource(R.string.taeg_valore, Formato.percentuale(taeg)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colore,
                    )
                }
            } else {
                Text(
                    stringResource(R.string.compila),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colore,
                )
            }
            Text(
                stringResource(R.string.nota_calcolo),
                style = MaterialTheme.typography.bodySmall,
                color = colore,
            )
        }
    }
}
