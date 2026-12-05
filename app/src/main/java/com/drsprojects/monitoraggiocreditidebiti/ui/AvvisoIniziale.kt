package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.drsprojects.monitoraggiocreditidebiti.R

/** Ricorda se l'utente ha già letto l'avviso iniziale. */
class PreferenzeAvviso(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("avviso", Context.MODE_PRIVATE)

    var accettato: Boolean
        get() = prefs.getBoolean(CHIAVE, false)
        set(valore) {
            prefs.edit().putBoolean(CHIAVE, valore).apply()
        }

    private companion object {
        /** Cambiare il numero per mostrare di nuovo l'avviso se il testo cambia. */
        const val CHIAVE = "accettato_v1"
    }
}

/** Avviso del primo avvio: si chiude solo con il pulsante di conferma. */
@Composable
fun AvvisoIniziale(onAccetta: () -> Unit) {
    var privacy by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        icon = { Icon(Icons.Default.Warning, contentDescription = null) },
        title = { Text(stringResource(R.string.avviso_titolo)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.avviso_sviluppo))
                Text(stringResource(R.string.avviso_responsabilita))
                TextButton(onClick = { privacy = true }, modifier = Modifier.testTag("avviso-privacy")) {
                    Text(stringResource(R.string.privacy_titolo))
                }
            }
        },
        confirmButton = {
            Button(onClick = onAccetta, modifier = Modifier.testTag("accetta-avviso")) {
                Text(stringResource(R.string.avviso_conferma))
            }
        },
    )
    if (privacy) PrivacyDialog(onChiudi = { privacy = false })
}
