package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.data.EffettoVersamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.VariazioneTasso
import com.drsprojects.monitoraggiocreditidebiti.data.VersamentoExtra
import com.drsprojects.monitoraggiocreditidebiti.domain.RiepilogoPosizione
import java.time.LocalDate

/** Variazioni di tasso e versamenti extra di una posizione. */
@Composable
fun ModifichePiano(
    p: Posizione,
    riepilogo: RiepilogoPosizione,
    oggi: LocalDate,
    onSalva: (Posizione) -> Unit,
) {
    var cambiaTasso by remember { mutableStateOf(false) }
    var versamento by remember { mutableStateOf(false) }

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Modifiche al piano", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { cambiaTasso = true },
                    enabled = !riepilogo.chiusa,
                    modifier = Modifier.weight(1f).testTag("cambia-tasso"),
                ) { Text("Cambia tasso") }
                FilledTonalButton(
                    onClick = { versamento = true },
                    enabled = riepilogo.residuo > 0,
                    modifier = Modifier.weight(1f).testTag("versamento-extra"),
                ) { Text("Versamento extra") }
            }
            p.variazioni.forEach { v ->
                VoceModifica("Dalla rata ${v.daRata}: TAN ${Formato.numeroInput(v.tasso)} %") {
                    onSalva(p.copy(variazioni = p.variazioni - v))
                }
            }
            p.versamenti.forEach { v ->
                VoceModifica(
                    "${Formato.data(v.data)} · ${Formato.euro(v.importo)} · ${v.effetto.etichetta.lowercase()}",
                ) {
                    onSalva(p.copy(versamenti = p.versamenti - v))
                }
            }
        }
    }

    if (cambiaTasso) {
        CambiaTassoDialog(
            p = p,
            rataIniziale = riepilogo.prossimaRata?.numero ?: 1,
            onConferma = { nuova ->
                val altre = p.variazioni.filterNot { it.daRata == nuova.daRata }
                onSalva(p.copy(variazioni = (altre + nuova).sortedBy { it.daRata }))
                cambiaTasso = false
            },
            onChiudi = { cambiaTasso = false },
        )
    }
    if (versamento) {
        VersamentoDialog(
            p = p,
            residuo = riepilogo.residuo,
            oggi = oggi,
            onConferma = { nuovo ->
                onSalva(p.copy(versamenti = (p.versamenti + nuovo).sortedBy { it.data }))
                versamento = false
            },
            onChiudi = { versamento = false },
        )
    }
}

@Composable
private fun VoceModifica(testo: String, onElimina: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(testo, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = onElimina) {
            Icon(Icons.Default.Delete, contentDescription = "Elimina modifica")
        }
    }
}

@Composable
private fun CambiaTassoDialog(
    p: Posizione,
    rataIniziale: Int,
    onConferma: (VariazioneTasso) -> Unit,
    onChiudi: () -> Unit,
) {
    var daRata by remember { mutableStateOf(rataIniziale.toString()) }
    var tasso by remember { mutableStateOf("") }
    val daRataNum = daRata.trim().toIntOrNull()?.takeIf { it in 1..p.durataMesi }
    val tassoNum = Formato.parseTasso(tasso)

    AlertDialog(
        onDismissRequest = onChiudi,
        title = { Text("Nuovo tasso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = daRata,
                    onValueChange = { daRata = it },
                    label = { Text("Dalla rata numero") },
                    isError = daRataNum == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = tasso,
                    onValueChange = { tasso = it },
                    label = { Text("TAN annuo (%)") },
                    isError = tasso.isNotBlank() && tassoNum == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("nuovo-tan"),
                )
                Text("La rata viene ricalcolata sul residuo.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                enabled = daRataNum != null && tassoNum != null,
                onClick = {
                    if (daRataNum != null && tassoNum != null) onConferma(VariazioneTasso(daRataNum, tassoNum))
                },
            ) { Text("Conferma") }
        },
        dismissButton = { TextButton(onClick = onChiudi) { Text("Annulla") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VersamentoDialog(
    p: Posizione,
    residuo: Double,
    oggi: LocalDate,
    onConferma: (VersamentoExtra) -> Unit,
    onChiudi: () -> Unit,
) {
    var importo by remember { mutableStateOf("") }
    var data by remember { mutableStateOf(oggi) }
    var effetto by remember { mutableStateOf(EffettoVersamento.RIDUCI_DURATA) }
    val importoNum = Formato.parseImporto(importo)?.takeIf { it > 0 && it <= residuo + 0.001 }
    val dataValida = !data.isBefore(p.dataInizio) && !data.isAfter(oggi)

    AlertDialog(
        onDismissRequest = onChiudi,
        title = { Text("Versamento extra") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = importo,
                    onValueChange = { importo = it },
                    label = { Text("Capitale versato (€)") },
                    supportingText = { Text("Residuo: ${Formato.euro(residuo)}") },
                    isError = importo.isNotBlank() && importoNum == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("importo-extra"),
                )
                TextButton(onClick = { importo = Formato.importoInput(residuo) }) { Text("Estingui tutto") }
                CampoData(data = data, onData = { data = it }, label = "Data versamento", tag = "data-extra")
                if (!dataValida) {
                    Text(
                        "La data deve essere tra l'erogazione e oggi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    EffettoVersamento.entries.forEachIndexed { indice, e ->
                        SegmentedButton(
                            selected = effetto == e,
                            onClick = { effetto = e },
                            shape = SegmentedButtonDefaults.itemShape(indice, EffettoVersamento.entries.size),
                            label = { Text(e.etichetta) },
                        )
                    }
                }
                Text("Eventuali penali non sono calcolate.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                enabled = importoNum != null && dataValida,
                onClick = { if (importoNum != null) onConferma(VersamentoExtra(data, importoNum, effetto)) },
            ) { Text("Conferma") }
        },
        dismissButton = { TextButton(onClick = onChiudi) { Text("Annulla") } },
    )
}
