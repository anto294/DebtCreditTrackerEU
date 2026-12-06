package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.domain.Csv
import android.net.Uri
import android.widget.Toast
import com.drsprojects.monitoraggiocreditidebiti.data.runCatchingCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

/** Relative column widths: number, due date, payment, principal, interest, balance. */
private val ColumnWeights = listOf(0.6f, 1.35f, 1.1f, 1.1f, 1.05f, 1.45f)

/** Full-screen table with the estimated amortization schedule. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleDialog(position: Position, onClose: () -> Unit) {
    val schedule = remember(position) { Amortization.schedule(position) }
    val aprc = remember(position) { Amortization.aprc(position) }
    val totalFees = schedule.sumOf { it.fee }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val csvHeaders = listOf(
        R.string.column_number, R.string.column_due, R.string.column_installment, R.string.column_principal,
        R.string.column_interest, R.string.column_fees, R.string.column_balance, R.string.column_rate,
    ).map { stringResource(it) }
    val savedMessage = stringResource(R.string.export_saved)
    val failedMessage = stringResource(R.string.export_failed)

    /** Writes the file chosen by the user, then says whether it worked. */
    fun save(uri: Uri, write: (OutputStream) -> Unit) {
        scope.launch(Dispatchers.IO) {
            val saved = runCatchingCancellable {
                checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use(write)
            }.isSuccess
            withContext(Dispatchers.Main) {
                Toast.makeText(context, if (saved) savedMessage else failedMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) save(uri) { it.write(Csv.schedule(schedule, csvHeaders).toByteArray()) }
    }

    val exportPdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) save(uri) { SchedulePdf.write(context, position, schedule, aprc, it) }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        DialogSystemBars()
        Scaffold(
            modifier = Modifier.fillMaxSize().testTag("schedule"),
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.estimated_schedule)) },
                    actions = {
                        TextButton(
                            onClick = { exportPdf.launch("amortization-schedule.pdf") },
                            modifier = Modifier.testTag("export-pdf"),
                        ) { Text(stringResource(R.string.pdf)) }
                        TextButton(onClick = { export.launch("amortization-schedule.csv") }) {
                            Text(stringResource(R.string.csv))
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                        }
                    },
                )
            },
        ) { padding ->
            Column(Modifier.padding(padding).padding(horizontal = 8.dp)) {
                Text(
                    stringResource(R.string.schedule_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
                TableRow(
                    cells = listOf(
                        stringResource(R.string.column_number),
                        stringResource(R.string.column_due),
                        stringResource(R.string.column_installment),
                        stringResource(R.string.column_principal),
                        stringResource(R.string.column_interest),
                        stringResource(R.string.column_balance),
                    ),
                    modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer),
                    bold = true,
                )
                LazyColumn(Modifier.weight(1f)) {
                    itemsIndexed(schedule, key = { _, it -> it.number }) { index, installment ->
                        TableRow(
                            cells = listOf(
                                installment.number.toString(),
                                Format.shortDate(installment.dueDate),
                                Format.figure(installment.amount),
                                Format.figure(installment.principalPart),
                                Format.figure(installment.interestPart),
                                Format.figure(installment.balanceAfter),
                            ),
                            modifier = if (index % 2 == 1) {
                                Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                            } else {
                                Modifier
                            },
                        )
                    }
                }
                HorizontalDivider()
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(
                        stringResource(R.string.total_installments, Format.money(schedule.sumOf { it.amount })),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        stringResource(
                            R.string.principal_and_interest,
                            Format.money(schedule.sumOf { it.principalPart }),
                            Format.money(schedule.sumOf { it.interestPart }),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (totalFees > 0) {
                        Text(
                            stringResource(R.string.fees_on_installments, Format.money(totalFees)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (aprc != null) {
                        Text(
                            stringResource(R.string.aprc_value, Format.percent(aprc)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TableRow(cells: List<String>, modifier: Modifier = Modifier, bold: Boolean = false) {
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
        cells.forEachIndexed { index, text ->
            Text(
                text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                textAlign = if (index >= 2) TextAlign.End else TextAlign.Start,
                maxLines = 1,
                modifier = Modifier.weight(ColumnWeights[index]),
            )
        }
    }
}
