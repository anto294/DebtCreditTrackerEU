package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.domain.Counterparties

/**
 * Counterparty field with suggestions taken from the names already entered by the user.
 * Free text is always allowed: a new name is simply saved with the position.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterpartyField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    knownNames: List<String>,
    onForget: (String) -> Unit = {},
) {
    var open by remember { mutableStateOf(false) }
    val suggestions = if (open) Counterparties.suggest(value, knownNames) else emptyList()

    ExposedDropdownMenuBox(expanded = suggestions.isNotEmpty(), onExpandedChange = { open = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                open = true
            },
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.counterparty_example)) },
            singleLine = true,
            trailingIcon = {
                if (suggestions.isNotEmpty()) ExposedDropdownMenuDefaults.TrailingIcon(expanded = true)
            },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) open = true }
                .testTag("counterparty"),
        )
        ExposedDropdownMenu(expanded = suggestions.isNotEmpty(), onDismissRequest = { open = false }) {
            suggestions.forEach { suggestion ->
                DropdownMenuItem(
                    text = { Text(suggestion) },
                    trailingIcon = {
                        IconButton(onClick = { onForget(suggestion) }, modifier = Modifier.testTag("forget-$suggestion")) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(R.string.forget_name, suggestion),
                            )
                        }
                    },
                    onClick = {
                        onValueChange(suggestion)
                        open = false
                    },
                )
            }
        }
    }
}
