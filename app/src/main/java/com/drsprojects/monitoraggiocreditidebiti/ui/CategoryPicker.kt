package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Category
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType

/**
 * Shows the chosen category; tapping it opens a dialog to pick another one among those of [type].
 * A category of the other list chosen by an older version stays offered, so it is not lost silently.
 */
@Composable
fun CategoryPicker(category: Category, type: PositionType, onPick: (Category) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val offered = Category.offeredFor(type).let { if (category in it) it else listOf(category) + it }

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

    // A dialog rather than a bottom sheet: a sheet that can be dragged to a larger size fights with
    // the list's own scrolling, and on some phones the taps on the options were lost once expanded.
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(stringResource(R.string.choose_category)) },
            text = {
                LazyColumn(Modifier.selectableGroup()) {
                    items(offered) { option ->
                        ListItem(
                            leadingContent = { Icon(option.icon(), contentDescription = null) },
                            trailingContent = {
                                if (option == category) {
                                    Icon(Icons.Default.Check, contentDescription = stringResource(R.string.option_selected))
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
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
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }
}
