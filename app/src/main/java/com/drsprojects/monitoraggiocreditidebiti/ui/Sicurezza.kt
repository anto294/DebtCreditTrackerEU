package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.drsprojects.monitoraggiocreditidebiti.sicurezza.Autenticazione

private tailrec fun Context.activity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

/** Schermata mostrata al posto dei dati finché l'utente non si autentica. */
@Composable
fun SchermataBlocco(onSbloccato: () -> Unit) {
    val contesto = LocalContext.current
    val titolo = stringResource(R.string.sblocca_dati)
    val sblocca = {
        val activity = contesto.activity()
        // Se il blocco schermo è stato rimosso dal telefono non si deve restare chiusi fuori.
        if (!Autenticazione.disponibile(contesto)) {
            onSbloccato()
        } else if (activity != null) {
            Autenticazione.richiedi(activity, titolo, onSbloccato)
        }
    }
    LaunchedEffect(Unit) { sblocca() }

    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(64.dp))
        Text(stringResource(R.string.app_bloccata), style = MaterialTheme.typography.headlineSmall)
        Button(onClick = sblocca) { Text(stringResource(R.string.sblocca)) }
    }
}

@Composable
fun SezioneBlocco(attivo: Boolean, onCambia: (Boolean) -> Unit) {
    val contesto = LocalContext.current
    val disponibile = remember { Autenticazione.disponibile(contesto) }
    val titoloConferma = stringResource(R.string.conferma_identita)

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.blocco), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(
                    if (disponibile || attivo) R.string.blocco_descrizione else R.string.blocco_non_disponibile,
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(
            checked = attivo,
            enabled = disponibile || attivo,
            onCheckedChange = { nuovo ->
                // Sia per attivare sia per disattivare serve autenticarsi.
                val activity = contesto.activity()
                if (!disponibile) {
                    onCambia(false)
                } else if (activity != null) {
                    Autenticazione.richiedi(activity, titoloConferma) { onCambia(nuovo) }
                }
            },
            modifier = Modifier.testTag("blocco"),
        )
    }
}
