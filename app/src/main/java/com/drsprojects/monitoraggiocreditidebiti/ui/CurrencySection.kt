package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import java.util.Currency

/** "EUR · Euro"; just the code when this device does not know it. */
private fun currencyLabel(code: String, locale: java.util.Locale): String {
    val name = runCatching { Currency.getInstance(code).getDisplayName(locale) }.getOrNull()
    return if (name == null) code else "$code · $name"
}

/** Choice of the currency of the ledger. A change only relabels the amounts, so it asks for confirmation. */
@Composable
fun CurrencySection(currency: String, onChange: (String) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    var choosing by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf<String?>(null) }

    // Same layout as the language and theme sections: title, then the control over the full width.
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.currency_title), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(
            onClick = { choosing = true },
            modifier = Modifier.fillMaxWidth().testTag("currency"),
        ) { Text(currencyLabel(currency, locale)) }
        Text(
            stringResource(R.string.currency_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(stringResource(R.string.currency_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    val shown = (listOf(currency) + Currencies.offered).distinct()
                    shown.forEach { code ->
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(selected = code == currency, role = Role.RadioButton) {
                                    choosing = false
                                    if (code != currency) pending = code
                                }
                                .padding(vertical = 4.dp)
                                .testTag("currency-$code"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RadioButton(selected = code == currency, onClick = null)
                            Text(currencyLabel(code, locale))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    pending?.let { code ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.currency_change_title, code)) },
            text = { DialogText(stringResource(R.string.currency_change_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pending = null
                        onChange(code)
                    },
                    modifier = Modifier.testTag("currency-confirm"),
                ) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
