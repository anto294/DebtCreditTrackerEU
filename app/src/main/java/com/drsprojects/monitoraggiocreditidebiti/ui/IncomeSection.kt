package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.domain.IncomeLoad

/** Card with the income, the monthly installments and the percentage they weigh. */
@Composable
fun IncomeCard(
    load: IncomeLoad,
    incomes: List<Income>,
    onSave: (Income) -> Unit,
    onDelete: (Income) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val preferences = remember { LoadPreferences(context) }
    var threshold by remember { mutableDoubleStateOf(preferences.threshold()) }

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SideBySide(
                Modifier.fillMaxWidth(),
                minStartFraction = 0.4f,
                start = { Text(stringResource(R.string.income_title), style = MaterialTheme.typography.titleSmall) },
                end = {
                    // In a Box: once stacked the button stays at its own size, at the start.
                    Box {
                        TextButton(onClick = { editing = true }, modifier = Modifier.testTag("manage-income")) {
                            Text(stringResource(if (incomes.isEmpty()) R.string.income_add else R.string.income_manage))
                        }
                    }
                },
            )
            val percent = load.percent
            if (percent == null) {
                Text(
                    stringResource(R.string.income_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            } else {
                val high = percent > threshold
                val barColor = if (high) colors.error else colors.primary
                Text(
                    stringResource(R.string.income_share, Format.percent(percent)),
                    style = MaterialTheme.typography.headlineSmall,
                    color = barColor,
                    modifier = Modifier.testTag("income-percent"),
                )
                if (high) {
                    // Not only the color: the warning is also written, for screen readers and color blindness.
                    Text(
                        stringResource(R.string.income_above_threshold, Format.percent(threshold)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = barColor,
                        modifier = Modifier.testTag("income-warning"),
                    )
                }
                val fraction = (percent / 100).coerceIn(0.0, 1.0).toFloat()
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(colors.outlineVariant)
                        .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(barColor),
                    )
                }
                LabeledAmount(stringResource(R.string.income_monthly), load.monthlyIncome)
                LabeledAmount(stringResource(R.string.income_installments), load.monthlyInstallments)
                load.debts.forEach { (position, installment) ->
                    val share = load.percentOf(installment) ?: 0.0
                    SideBySide(
                        Modifier.fillMaxWidth(),
                        minStartFraction = 0.4f,
                        verticalAlignment = Alignment.Top,
                        start = { Text(position.name, style = MaterialTheme.typography.bodySmall) },
                        end = {
                            Text(
                                "${Format.money(installment)} · ${Format.percent(share)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        },
                    )
                }
                Text(
                    stringResource(R.string.income_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }

    if (editing) {
        IncomeDialog(
            incomes = incomes,
            threshold = threshold,
            onThreshold = {
                preferences.setThreshold(it)
                threshold = preferences.threshold()
            },
            onSave = onSave,
            onDelete = onDelete,
            onClose = { editing = false },
        )
    }
}

@Composable
private fun LabeledAmount(label: String, amount: Double) {
    SideBySide(
        Modifier.fillMaxWidth(),
        minStartFraction = 0.4f,
        verticalAlignment = Alignment.Top,
        start = {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        end = { Text(Format.money(amount), style = MaterialTheme.typography.bodyMedium) },
    )
}

/** Lists the incomes with a delete button and a form to add a new one. */
@Composable
private fun IncomeDialog(
    incomes: List<Income>,
    threshold: Double,
    onThreshold: (Double) -> Unit,
    onSave: (Income) -> Unit,
    onDelete: (Income) -> Unit,
    onClose: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    val amount = Format.parseAmount(amountText)?.takeIf { it > 0 }
    var thresholdText by rememberSaveable { mutableStateOf(Format.numberInput(threshold)) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.income_dialog_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                incomes.forEach { income ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(income.name, style = MaterialTheme.typography.bodyLarge)
                            Text(Format.money(income.monthlyAmount), style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onDelete(income) }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.income_delete))
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.income_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("income-name"),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(stringResource(R.string.income_amount)) },
                    singleLine = true,
                    isError = amountText.isNotBlank() && amount == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("income-amount"),
                )
                FilledTonalButton(
                    enabled = name.isNotBlank() && amount != null,
                    onClick = {
                        if (amount != null) {
                            onSave(Income(name = name.trim(), monthlyAmount = amount))
                            name = ""
                            amountText = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("income-save"),
                ) { Text(stringResource(R.string.income_add)) }
                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { text ->
                        thresholdText = text
                        Format.parseRate(text)?.takeIf { it >= LoadPreferences.MIN_THRESHOLD }?.let(onThreshold)
                    },
                    label = { Text(stringResource(R.string.income_threshold)) },
                    supportingText = { Text(stringResource(R.string.income_threshold_help)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("income-threshold"),
                )
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.close)) } },
    )
}
