package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import java.time.LocalDate

/** Archived debts and credits: they can be restored or deleted from here. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(
    positions: List<Position>,
    payments: List<Payment>,
    today: LocalDate,
    onOpen: (Long) -> Unit,
    onRestore: (Position) -> Unit,
    onDelete: (Position) -> Unit,
    onBack: () -> Unit,
) {
    var toDelete by remember { mutableStateOf<Position?>(null) }
    var toRestore by remember { mutableStateOf<Position?>(null) }
    val archived = remember(positions) { positions.filter { it.archived } }
    val paymentsByPosition = remember(payments) { payments.groupBy { it.positionId } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.archive)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (archived.isEmpty()) {
                item { Text(stringResource(R.string.archive_empty), Modifier.padding(8.dp)) }
            }
            items(archived, key = { it.id }) { position ->
                val summary = remember(position, paymentsByPosition, today) {
                    Amortization.summarize(position, paymentsByPosition[position.id].orEmpty(), today)
                }
                Card(
                    onClick = { onOpen(position.id) },
                    modifier = Modifier.fillMaxWidth().testTag("archived-${position.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(position.category.icon(), contentDescription = null)
                            SideBySide(
                                Modifier.weight(1f),
                                start = {
                                    Column {
                                        Text(position.name, style = MaterialTheme.typography.titleMedium)
                                        val type = if (position.type == PositionType.DEBT) R.string.debt else R.string.credit
                                        Text(
                                            joinParts(stringResource(type), position.counterparty),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                },
                                end = { Text(Format.money(summary.balance), style = MaterialTheme.typography.titleMedium) },
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(
                                onClick = { toDelete = position },
                                modifier = Modifier.testTag("delete-${position.id}"),
                            ) {
                                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                            }
                            FilledTonalButton(
                                onClick = { toRestore = position },
                                modifier = Modifier.testTag("restore-${position.id}"),
                            ) {
                                Text(stringResource(R.string.restore))
                            }
                        }
                    }
                }
            }
        }
    }

    toRestore?.let { position ->
        RestoreConfirmation(
            name = position.name,
            onConfirm = {
                toRestore = null
                onRestore(position)
            },
            onDismiss = { toRestore = null },
        )
    }

    toDelete?.let { position ->
        DeleteConfirmation(
            name = position.name,
            onConfirm = {
                toDelete = null
                onDelete(position)
            },
            onDismiss = { toDelete = null },
        )
    }
}
