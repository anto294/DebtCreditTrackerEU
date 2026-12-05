package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.data.CategoriaPosizione

/**
 * Campo che mostra la categoria scelta. Toccandolo si apre un pannello
 * con l'elenco delle categorie: si sceglie con un tocco.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelettoreCategoria(
    categoria: CategoriaPosizione,
    onScegli: (CategoriaPosizione) -> Unit,
) {
    var pannelloAperto by rememberSaveable { mutableStateOf(false) }

    Card(
        onClick = { pannelloAperto = true },
        modifier = Modifier.fillMaxWidth().testTag("categoria"),
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(categoria.icona(), contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.categoria), style = MaterialTheme.typography.labelSmall)
                Text(stringResource(categoria.testo), style = MaterialTheme.typography.bodyLarge)
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = stringResource(R.string.scegli_categoria))
        }
    }

    if (pannelloAperto) {
        ModalBottomSheet(onDismissRequest = { pannelloAperto = false }) {
            Text(
                stringResource(R.string.scegli_categoria),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            CategoriaPosizione.entries.forEach { c ->
                ListItem(
                    leadingContent = { Icon(c.icona(), contentDescription = null) },
                    trailingContent = {
                        if (c == categoria) {
                            Icon(Icons.Default.Check, contentDescription = stringResource(R.string.selezionata))
                        }
                    },
                    modifier = Modifier
                        .clickable {
                            onScegli(c)
                            pannelloAperto = false
                        }
                        .testTag("cat-${c.name}"),
                ) {
                    Text(stringResource(c.testo))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
