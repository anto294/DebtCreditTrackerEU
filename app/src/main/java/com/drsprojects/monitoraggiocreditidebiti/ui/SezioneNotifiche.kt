package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.notifiche.ImpostazioniNotifiche
import com.drsprojects.monitoraggiocreditidebiti.notifiche.Notifiche

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SezioneNotifiche(
    impostazioni: ImpostazioniNotifiche,
    onCambia: (ImpostazioniNotifiche) -> Unit,
) {
    val contesto = LocalContext.current
    var negato by remember { mutableStateOf(false) }
    val richiesta = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concesso ->
        negato = !concesso
        if (concesso) onCambia(impostazioni.copy(attive = true))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.promemoria), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.promemoria_descrizione),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(
                checked = impostazioni.attive,
                onCheckedChange = { attive ->
                    if (attive && !Notifiche.permesso(contesto) &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                        richiesta.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onCambia(impostazioni.copy(attive = attive))
                    }
                },
                modifier = Modifier.testTag("notifiche"),
            )
        }
        if (impostazioni.attive) {
            val scelte = ImpostazioniNotifiche.SCELTE_PREAVVISO
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                scelte.forEachIndexed { indice, giorni ->
                    SegmentedButton(
                        selected = impostazioni.preavviso == giorni,
                        onClick = { onCambia(impostazioni.copy(preavviso = giorni)) },
                        shape = SegmentedButtonDefaults.itemShape(indice, scelte.size),
                        label = { Text(pluralStringResource(R.plurals.giorni, giorni, giorni)) },
                    )
                }
            }
        }
        if (negato) {
            Text(
                stringResource(R.string.permesso_negato),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
