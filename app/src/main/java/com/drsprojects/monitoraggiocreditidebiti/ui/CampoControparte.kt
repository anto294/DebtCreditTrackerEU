package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import com.drsprojects.monitoraggiocreditidebiti.domain.Controparti

/**
 * Campo controparte con suggerimenti di banche e finanziarie europee.
 * Il testo libero è sempre ammesso, quindi si può scrivere anche una persona.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoControparte(
    valore: String,
    onValoreChange: (String) -> Unit,
    label: String,
    suggerimentiAttivi: Boolean,
) {
    var aperto by remember { mutableStateOf(false) }
    val suggerimenti = if (suggerimentiAttivi && aperto) Controparti.suggerisci(valore) else emptyList()

    ExposedDropdownMenuBox(
        expanded = suggerimenti.isNotEmpty(),
        onExpandedChange = { aperto = it },
    ) {
        OutlinedTextField(
            value = valore,
            onValueChange = {
                onValoreChange(it)
                aperto = true
            },
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.esempio_controparte)) },
            singleLine = true,
            trailingIcon = {
                if (suggerimenti.isNotEmpty()) {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = true)
                }
            },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) aperto = true }
                .testTag("controparte"),
        )
        ExposedDropdownMenu(
            expanded = suggerimenti.isNotEmpty(),
            onDismissRequest = { aperto = false },
        ) {
            suggerimenti.forEach { s ->
                DropdownMenuItem(
                    text = { Text(s) },
                    onClick = {
                        onValoreChange(s)
                        aperto = false
                    },
                )
            }
        }
    }
}
