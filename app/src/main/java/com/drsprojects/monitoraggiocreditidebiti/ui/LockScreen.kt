package com.drsprojects.monitoraggiocreditidebiti.ui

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.security.Authentication

private tailrec fun Context.findActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Shown instead of the data until the user authenticates. */
@Composable
fun LockScreen(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val title = stringResource(R.string.sblocca_dati)
    val authenticate = {
        val activity = context.findActivity()
        // If the screen lock was removed from the phone the user must not be locked out.
        if (!Authentication.isAvailable(context)) {
            onUnlocked()
        } else if (activity != null) {
            Authentication.request(activity, title, onUnlocked)
        }
    }
    LaunchedEffect(Unit) { authenticate() }

    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(64.dp))
        Text(stringResource(R.string.app_bloccata), style = MaterialTheme.typography.headlineSmall)
        Button(onClick = authenticate) { Text(stringResource(R.string.sblocca)) }
    }
}

@Composable
fun LockSection(enabled: Boolean, onChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val available = remember { Authentication.isAvailable(context) }
    val confirmTitle = stringResource(R.string.conferma_identita)

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.blocco), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(
                    if (available || enabled) R.string.blocco_descrizione else R.string.blocco_non_disponibile,
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(
            checked = enabled,
            enabled = available || enabled,
            onCheckedChange = { wanted ->
                // Authentication is required both to enable and to disable.
                val activity = context.findActivity()
                if (!available) {
                    onChange(false)
                } else if (activity != null) {
                    Authentication.request(activity, confirmTitle) { onChange(wanted) }
                }
            },
            modifier = Modifier.testTag("app-lock"),
        )
    }
}
