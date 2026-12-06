package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Category

/** Shows the chosen category; tapping it opens a bottom sheet to pick another one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPicker(category: Category, onPick: (Category) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }

    Card(onClick = { open = true }, modifier = Modifier.fillMaxWidth().testTag("category")) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(category.icon(), contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.category), style = MaterialTheme.typography.labelSmall)
                Text(stringResource(category.labelRes), style = MaterialTheme.typography.bodyLarge)
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = stringResource(R.string.choose_category))
        }
    }

    if (open) {
        // Opened fully from the start: dragging a half-open sheet up competes with the list's own
        // scrolling and made taps on the options get lost on real devices.
        ModalBottomSheet(
            onDismissRequest = { open = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Text(
                stringResource(R.string.choose_category),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Column(Modifier.verticalScroll(rememberScrollState())) {
            Category.entries.forEach { option ->
                ListItem(
                    leadingContent = { Icon(option.icon(), contentDescription = null) },
                    trailingContent = {
                        if (option == category) {
                            Icon(Icons.Default.Check, contentDescription = stringResource(R.string.selected))
                        }
                    },
                    modifier = Modifier
                        .selectable(selected = option == category, role = Role.RadioButton) {
                            onPick(option)
                            open = false
                        }
                        .testTag("category-${option.name}"),
                ) {
                    Text(stringResource(option.labelRes))
                }
            }
            Spacer(Modifier.height(24.dp))
            }
        }
    }
}
