package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.Prepayment
import com.drsprojects.monitoraggiocreditidebiti.data.PrepaymentEffect
import com.drsprojects.monitoraggiocreditidebiti.data.RateChange
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.domain.PositionSummary
import com.drsprojects.monitoraggiocreditidebiti.domain.Simulation
import java.time.LocalDate

/** Rate changes and extra repayments of a position. */
@Composable
fun ScheduleChanges(
    position: Position,
    summary: PositionSummary,
    payments: List<Payment>,
    today: LocalDate,
    onSave: (Position) -> Unit,
) {
    var changingRate by rememberSaveable { mutableStateOf(false) }
    var repaying by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.schedule_changes),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("schedule-menu")) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.change_rate)) },
                            enabled = !summary.isClosed,
                            onClick = {
                                menuOpen = false
                                changingRate = true
                            },
                            modifier = Modifier.testTag("change-rate"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.extra_payment)) },
                            enabled = summary.balance > 0,
                            onClick = {
                                menuOpen = false
                                repaying = true
                            },
                            modifier = Modifier.testTag("extra-repayment"),
                        )
                    }
                }
            }
            position.rateChanges.forEach { change ->
                ChangeEntry(
                    stringResource(R.string.rate_change_entry, change.fromInstallment, Format.numberInput(change.annualRate)),
                ) {
                    onSave(position.copy(rateChanges = position.rateChanges - change))
                }
            }
            position.prepayments.forEach { prepayment ->
                ChangeEntry(
                    stringResource(
                        R.string.extra_payment_entry,
                        Format.date(prepayment.date),
                        Format.money(prepayment.amount),
                        stringResource(prepayment.effect.labelRes).lowercase(),
                    ),
                ) {
                    onSave(position.copy(prepayments = position.prepayments - prepayment))
                }
            }
        }
    }

    if (changingRate) {
        RateChangeDialog(
            suggestedInstallment = summary.nextInstallment?.number ?: 1,
            // Not the term typed in the form: extra payments may have made the schedule shorter, and a new rate
            // from an installment that no longer exists would do nothing.
            lastInstallment = summary.totalCount,
            onConfirm = { change ->
                val others = position.rateChanges.filterNot { it.fromInstallment == change.fromInstallment }
                onSave(position.copy(rateChanges = (others + change).sortedBy { it.fromInstallment }))
                changingRate = false
            },
            onDismiss = { changingRate = false },
        )
    }
    if (repaying) {
        PrepaymentDialog(
            position = position,
            payments = payments,
            balance = summary.balance,
            today = today,
            onConfirm = { prepayment ->
                onSave(position.copy(prepayments = (position.prepayments + prepayment).sortedBy { it.date }))
                repaying = false
            },
            onDismiss = { repaying = false },
        )
    }
}

@Composable
private fun ChangeEntry(text: String, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_change))
        }
    }
}

@Composable
private fun RateChangeDialog(
    suggestedInstallment: Int,
    lastInstallment: Int,
    onConfirm: (RateChange) -> Unit,
    onDismiss: () -> Unit,
) {
    var fromText by rememberSaveable { mutableStateOf(suggestedInstallment.toString()) }
    var rateText by rememberSaveable { mutableStateOf("") }
    // A new rate applies to the installments still to come: the ones already settled keep their amount.
    val earliest = suggestedInstallment.coerceIn(1, lastInstallment.coerceAtLeast(1))
    val from = fromText.trim().toIntOrNull()?.takeIf { it in earliest..lastInstallment }
    val rate = Format.parseRate(rateText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_rate)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fromText,
                    onValueChange = { fromText = it },
                    label = { Text(stringResource(R.string.from_installment)) },
                    isError = from == null,
                    supportingText = { Text(stringResource(R.string.rate_change_from_hint, earliest, lastInstallment)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text(stringResource(R.string.annual_nominal_rate)) },
                    isError = rateText.isNotBlank() && rate == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("new-rate"),
                )
                Text(stringResource(R.string.recalculation_note), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                enabled = from != null && rate != null,
                onClick = { if (from != null && rate != null) onConfirm(RateChange(from, rate)) },
            ) { Text(stringResource(R.string.confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrepaymentDialog(
    position: Position,
    payments: List<Payment>,
    balance: Double,
    today: LocalDate,
    onConfirm: (Prepayment) -> Unit,
    onDismiss: () -> Unit,
) {
    var amountText by rememberSaveable { mutableStateOf("") }
    var dateEpochDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    val date = LocalDate.ofEpochDay(dateEpochDay)
    var effect by rememberSaveable { mutableStateOf(PrepaymentEffect.REDUCE_TERM) }
    val repayable = remember(position, payments, date) { Amortization.repayable(position, payments, date) }
    val amount = Format.parseAmount(amountText)?.takeIf { it > 0 && it <= repayable.amount + 0.001 }
    val dateValid = !date.isBefore(position.startDate) && !date.isAfter(today)
    val prepayment = if (amount != null && dateValid) {
        Prepayment(date, amount, effect, repayable.fromInstallment)
    } else {
        null
    }
    val outcome = remember(position, prepayment) { prepayment?.let { Simulation.prepayment(position, it) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.extra_payment)) },
        text = {
            // Scrolls: with the keyboard open, large text or in landscape the effect and the outcome were cut off.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(stringResource(R.string.principal_repaid, Format.currencySymbol())) },
                    supportingText = {
                        // The installments already due are paid as they are, not with the extra payment.
                        val withoutDue = repayable.amount < balance
                        val label = if (withoutDue) R.string.outstanding_besides_due else R.string.outstanding_value
                        Text(stringResource(label, Format.money(repayable.amount)))
                    },
                    isError = amountText.isNotBlank() && amount == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("repaid-amount"),
                )
                TextButton(
                    onClick = { amountText = Format.amountInput(repayable.amount) },
                    enabled = repayable.amount > 0,
                    modifier = Modifier.testTag("repay-in-full"),
                ) {
                    Text(stringResource(R.string.payoff))
                }
                DateField(
                    date = date,
                    onDateChange = { dateEpochDay = it.toEpochDay() },
                    label = stringResource(R.string.extra_payment_date),
                    tag = "repayment-date",
                )
                if (!dateValid) {
                    Text(
                        stringResource(R.string.extra_payment_date_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().segmentRow()) {
                    PrepaymentEffect.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = effect == option,
                            onClick = { effect = option },
                            shape = SegmentedButtonDefaults.itemShape(index, PrepaymentEffect.entries.size),
                            modifier = Modifier.segment(),
                            label = { Text(stringResource(option.labelRes)) },
                        )
                    }
                }
                if (outcome != null) {
                    Text(
                        buildString {
                            append(stringResource(R.string.simulation_interest_saved, Format.money(outcome.interestSaved)))
                            if (outcome.installmentsSaved > 0) {
                                append('\n')
                                append(
                                    pluralStringResource(
                                        R.plurals.simulation_installments_saved,
                                        outcome.installmentsSaved,
                                        outcome.installmentsSaved,
                                    ),
                                )
                            }
                            outcome.newInstallment?.takeIf { effect == PrepaymentEffect.REDUCE_PAYMENT }?.let {
                                append('\n')
                                append(stringResource(R.string.simulation_new_installment, Format.money(it)))
                            }
                            outcome.newEndDate?.let {
                                append('\n')
                                append(stringResource(R.string.simulation_new_end, Format.date(it)))
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("simulation"),
                    )
                }
                Text(stringResource(R.string.prepayment_penalties), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                enabled = prepayment != null,
                onClick = { if (prepayment != null) onConfirm(prepayment) },
                modifier = Modifier.testTag("repayment-confirm"),
            ) { Text(stringResource(R.string.confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
