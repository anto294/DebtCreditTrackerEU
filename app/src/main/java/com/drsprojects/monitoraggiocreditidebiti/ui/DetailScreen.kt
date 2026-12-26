package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.domain.Analytics
import com.drsprojects.monitoraggiocreditidebiti.domain.Installment
import com.drsprojects.monitoraggiocreditidebiti.domain.PositionSummary
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import com.drsprojects.monitoraggiocreditidebiti.domain.Pending
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    id: Long,
    vm: LedgerViewModel,
    payments: List<Payment>,
    onBack: () -> Unit,
    onEdit: (Position) -> Unit,
) {
    val observed by remember(id) { vm.observePosition(id) }.collectAsStateWithLifecycle(initialValue = null)
    // Dialogs survive a rotation: the installment being edited is remembered by its number.
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var confirmArchive by rememberSaveable { mutableStateOf(false) }
    var confirmRestore by rememberSaveable { mutableStateOf(false) }
    var editingNumber by rememberSaveable { mutableStateOf<Int?>(null) }
    var showPaid by rememberSaveable { mutableStateOf(false) }
    var showSchedule by rememberSaveable { mutableStateOf(false) }
    val today by vm.today.collectAsStateWithLifecycle()
    val position = observed
    val schedule = remember(position) { position?.let(Amortization::schedule).orEmpty() }
    val editing = editingNumber?.let { number -> schedule.getOrNull(number - 1) }
    val paymentsByNumber = remember(payments, id) {
        payments.filter { it.positionId == id }.associateBy { it.installmentNumber }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                // A long name with large text would fill half the screen; TalkBack still reads all of it.
                title = {
                    Text(position?.name ?: stringResource(R.string.detail), maxLines = 2, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (position != null && !position.archived) {
                        IconButton(onClick = { onEdit(position) }) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                        }
                        IconButton(onClick = { confirmArchive = true }, modifier = Modifier.testTag("archive")) {
                            Icon(
                                painterResource(R.drawable.ic_archive),
                                contentDescription = stringResource(R.string.archive_action),
                            )
                        }
                    } else if (position != null) {
                        // Deletion is only possible from the archive.
                        IconButton(onClick = { confirmRestore = true }, modifier = Modifier.testTag("restore")) {
                            Icon(
                                painterResource(R.drawable.ic_restore),
                                contentDescription = stringResource(R.string.restore_to_active),
                            )
                        }
                        IconButton(onClick = { confirmDelete = true }, modifier = Modifier.testTag("delete")) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (position == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val summary = remember(position, paymentsByNumber, today) {
                Amortization.summarize(position, paymentsByNumber.values.toList(), today)
            }
            // Paid installments newest first, open ones in due date order.
            val (paid, open) = remember(schedule, paymentsByNumber) {
                schedule.partition { paymentsByNumber[it.number]?.partial == false }
            }
            val wording = Wording(position.type)

            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (position.archived) {
                    item {
                        Text(
                            stringResource(R.string.archived_notice),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                item { ProgressPanel(position, summary, today) }
                item { PositionData(position, summary, onShowSchedule = { showSchedule = true }) }
                // Nothing to draw for a loan repaid before its first installment.
                if (schedule.isNotEmpty()) item {
                    Card(
                        Modifier.fillMaxWidth().testTag("balance-chart"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.chart_title_balance), style = MaterialTheme.typography.titleSmall)
                            BalanceChart(position.principal, schedule, summary.paidCount, summary.balance)
                        }
                    }
                }
                item { AttachmentsCard(position, vm) }
                if (!position.archived) {
                    item { ScheduleChanges(position, summary, today, onSave = vm::updateSchedule) }
                    val next = open.firstOrNull()
                    if (position.type == PositionType.CREDIT && next != null) {
                        item {
                            val context = LocalContext.current
                            val message = stringResource(
                                R.string.reminder_message,
                                position.counterparty.ifBlank { position.name },
                                // Only what is left: a part may have been paid already.
                                Format.money(Analytics.remaining(next, paymentsByNumber.values.toList())),
                                Format.date(next.dueDate),
                                position.name,
                            )
                            FilledTonalButton(
                                onClick = {
                                    val send = Intent(Intent.ACTION_SEND)
                                        .setType("text/plain")
                                        .putExtra(Intent.EXTRA_TEXT, message)
                                    context.startActivity(Intent.createChooser(send, null))
                                },
                                modifier = Modifier.fillMaxWidth().testTag("send-reminder"),
                            ) { Text(stringResource(R.string.send_reminder)) }
                        }
                    }
                }
                item {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp).segmentRow()) {
                        SegmentedButton(
                            selected = !showPaid,
                            onClick = { showPaid = false },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.segment().testTag("view-open"),
                            label = { Text(stringResource(wording.openCount, open.size)) },
                        )
                        SegmentedButton(
                            selected = showPaid,
                            onClick = { showPaid = true },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.segment().testTag("view-paid"),
                            label = { Text(stringResource(wording.paidCount, paid.size)) },
                        )
                    }
                }

                if (showPaid) {
                    if (paid.isEmpty()) {
                        item { EmptyMessage(stringResource(R.string.none_recorded)) }
                    }
                    items(paid.asReversed(), key = { it.number }) { installment ->
                        PaidRow(
                            installment = installment,
                            payment = paymentsByNumber.getValue(installment.number),
                            wording = wording,
                            onOpen = { if (!position.archived) editingNumber = installment.number },
                        )
                    }
                } else {
                    if (open.isEmpty()) {
                        item { EmptyMessage(stringResource(R.string.all_settled)) }
                    }
                    items(open, key = { it.number }) { installment ->
                        OpenRow(
                            installment = installment,
                            partial = paymentsByNumber[installment.number],
                            overdue = installment.dueDate.isBefore(today),
                            isNext = installment.number == open.first().number,
                            wording = wording,
                            onSettle = if (position.archived) null else ({ vm.markPaid(position, installment) }),
                            onOpen = { if (!position.archived) editingNumber = installment.number },
                        )
                    }
                }
            }
        }
    }

    val installment = editing
    if (installment != null && position != null) {
        PaymentDialog(
            installment = installment,
            payment = paymentsByNumber[installment.number],
            onConfirm = { amount, date ->
                vm.recordPayment(position, installment, amount, date)
                editingNumber = null
            },
            onRemove = {
                vm.voidPayment(position, installment)
                editingNumber = null
            },
            onDismiss = { editingNumber = null },
        )
    }

    if (showSchedule && position != null) {
        ScheduleDialog(position = position, onClose = { showSchedule = false })
    }

    if (confirmArchive && position != null) {
        ArchiveConfirmation(
            name = position.name,
            onConfirm = {
                confirmArchive = false
                vm.archive(position)
            },
            onDismiss = { confirmArchive = false },
        )
    }

    if (confirmRestore && position != null) {
        RestoreConfirmation(
            name = position.name,
            onConfirm = {
                confirmRestore = false
                vm.restore(position)
            },
            onDismiss = { confirmRestore = false },
        )
    }

    if (confirmDelete && position != null) {
        DeleteConfirmation(
            name = position.name,
            onConfirm = {
                confirmDelete = false
                vm.delete(position)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** Different wording for debts (pay) and credits (receive). */
private class Wording(type: PositionType) {
    private val debt = type == PositionType.DEBT
    val openCount = if (debt) R.string.to_pay else R.string.to_receive
    val paidCount = if (debt) R.string.paid else R.string.received
    val settledOn = if (debt) R.string.paid_on else R.string.received_on
    val action = if (debt) R.string.pay else R.string.collect
}

/** Colored panel with progress ring and outstanding balance. */
@Composable
private fun ProgressPanel(position: Position, summary: PositionSummary, today: LocalDate) {
    val fraction = if (summary.totalCount == 0) 0f else summary.paidCount.toFloat() / summary.totalCount
    // With large text the amount no longer fits next to the ring: it goes under it.
    SideBySide(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(heroBrush())
            .padding(20.dp),
        spacing = 20.dp,
        stackedSpacing = 16.dp,
        minStartFraction = 0f,
        wrapEnd = true,
        start = { ProgressRing(fraction) },
        end = { ProgressText(position, summary, today) },
    )
}

@Composable
private fun ProgressRing(fraction: Float) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.titleLarge
    // 88 dp, or larger when the widest percentage needs it (large text): it must stay inside the ring.
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val side = remember(style, density) {
        val widest = measurer.measure(Format.wholePercent(100), style).size
        with(density) { maxOf(88.dp, maxOf(widest.width, widest.height).toDp() + 32.dp) }
    }
    Box(Modifier.size(side), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { fraction },
            modifier = Modifier.matchParentSize(),
            color = colors.onPrimary,
            trackColor = colors.onPrimary.copy(alpha = 0.25f),
            strokeWidth = 8.dp,
        )
        Text(Format.wholePercent((fraction * 100).toInt()), style = style, color = colors.onPrimary)
    }
}

@Composable
private fun ProgressText(position: Position, summary: PositionSummary, today: LocalDate) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(R.string.outstanding), style = MaterialTheme.typography.labelLarge, color = colors.onPrimary)
        AmountText(Format.money(summary.balance), MaterialTheme.typography.headlineMedium, colors.onPrimary)
        Text(
            joinParts(
                stringResource(R.string.installments_of, summary.paidCount, summary.totalCount),
                position.counterparty,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onPrimary,
        )
        // The same dot as on the app icon: amber when due today, redder with every day of delay.
        val daysLate = summary.nextInstallment?.let { ChronoUnit.DAYS.between(it.dueDate, today).toInt() }
        if (!position.archived && daysLate != null && daysLate >= 0) {
            Row(
                Modifier.padding(top = 6.dp).testTag("due-dot"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(Color(Pending.color(daysLate))))
                Text(
                    if (daysLate == 0) {
                        stringResource(R.string.pending_due_today)
                    } else {
                        pluralStringResource(R.plurals.days_late, daysLate, daysLate)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun PositionData(position: Position, summary: PositionSummary, onShowSchedule: () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth()
                    .clickable(
                        onClickLabel = stringResource(if (expanded) R.string.hide_data else R.string.show_data),
                        role = Role.Button,
                    ) { expanded = !expanded }
                    .testTag("data-card"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.data), style = MaterialTheme.typography.titleSmall)
                    if (!expanded) {
                        Text(
                            stringResource(
                                R.string.data_summary,
                                Format.money(summary.currentInstallment),
                                Format.numberInput(position.annualRate),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onShowSchedule, modifier = Modifier.testTag("schedule-info")) {
                    Icon(Icons.Default.Info, contentDescription = stringResource(R.string.schedule_info))
                }
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(if (expanded) R.string.hide_data else R.string.show_data),
                )
            }
            if (!expanded) return@Column
            DataRow(stringResource(R.string.category), stringResource(position.category.labelRes))
            DataRow(stringResource(R.string.principal), Format.money(position.principal))
            DataRow(
                stringResource(R.string.nominal_rate),
                stringResource(R.string.percentage, Format.numberInput(position.annualRate)),
            )
            DataRow(
                stringResource(R.string.term),
                pluralStringResource(R.plurals.months_count, position.termMonths, position.termMonths),
            )
            DataRow(stringResource(R.string.disbursement_date), Format.date(position.startDate))
            DataRow(stringResource(R.string.monthly_installment), Format.money(summary.currentInstallment))
            DataRow(stringResource(R.string.total_interest), Format.money(summary.totalInterest))
            position.firstDueDate?.let { DataRow(stringResource(R.string.first_installment), Format.date(it)) }
            if (position.upfrontFees > 0) {
                DataRow(stringResource(R.string.upfront_fees), Format.money(position.upfrontFees))
            }
            if (position.installmentFee > 0) {
                DataRow(stringResource(R.string.installment_fee), Format.money(position.installmentFee))
            }
            val aprc = remember(position) { Amortization.aprc(position) }
            if (aprc != null) DataRow(stringResource(R.string.aprc), Format.percent(aprc))
            DataRow(
                stringResource(R.string.automatic_recording),
                stringResource(if (position.autoPay) R.string.yes else R.string.no),
            )
            if (position.notes.isNotBlank()) {
                Text(position.notes, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun DataRow(label: String, value: String) {
    SideBySide(
        Modifier.fillMaxWidth(),
        minStartFraction = 0.4f,
        verticalAlignment = Alignment.Top,
        start = {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        end = { Text(value, style = MaterialTheme.typography.bodyMedium) },
    )
}

/** Compact row of a settled installment: tap to edit or remove the payment. */
@Composable
private fun PaidRow(installment: Installment, payment: Payment, wording: Wording, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth().testTag("installment-${installment.number}"),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Check, contentDescription = null, tint = colors.onPrimary)
            }
            SideBySide(
                Modifier.weight(1f),
                start = {
                    Column {
                        Text(
                            stringResource(R.string.installment_number, installment.number),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            stringResource(wording.settledOn, Format.date(payment.paidOn)),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                },
                end = {
                    Text(Format.money(payment.amount), style = MaterialTheme.typography.titleMedium, color = colors.primary)
                },
            )
        }
    }
}

/** Open installment with a button to settle it. Tap the row to enter amount and date. */
@Composable
private fun OpenRow(
    installment: Installment,
    partial: Payment?,
    overdue: Boolean,
    isNext: Boolean,
    wording: Wording,
    onSettle: (() -> Unit)?,
    onOpen: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val background = when {
        overdue -> colors.errorContainer
        isNext -> colors.primaryContainer
        else -> colors.surfaceContainer
    }
    val content = when {
        overdue -> colors.onErrorContainer
        isNext -> colors.onPrimaryContainer
        else -> colors.onSurface
    }
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth().testTag("installment-${installment.number}"),
        colors = CardDefaults.cardColors(containerColor = background, contentColor = content),
    ) {
        SideBySide(
            Modifier.fillMaxWidth().padding(14.dp),
            stackedSpacing = 8.dp,
            start = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val title = when {
                        overdue -> R.string.installment_overdue
                        isNext -> R.string.installment_next
                        else -> R.string.installment_number
                    }
                    Text(stringResource(title, installment.number), style = MaterialTheme.typography.labelLarge)
                    Text(Format.money(installment.amount), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.due_on, Format.date(installment.dueDate)),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        stringResource(
                            R.string.principal_and_interest,
                            Format.money(installment.principalPart),
                            Format.money(installment.interestPart),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (partial != null) {
                        Text(
                            stringResource(R.string.partial_payment, Format.money(partial.amount), Format.date(partial.paidOn)),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            end = {
                if (onSettle != null) {
                    val tag = Modifier.testTag("settle-${installment.number}")
                    // On the colored card of the next or a late installment a tonal button has the color of
                    // the card itself and no longer looks like a button.
                    if (overdue || isNext) {
                        Button(onClick = onSettle, modifier = tag) { Text(stringResource(wording.action)) }
                    } else {
                        FilledTonalButton(onClick = onSettle, modifier = tag) { Text(stringResource(wording.action)) }
                    }
                }
            },
        )
    }
}

@Composable
private fun EmptyMessage(message: String) {
    Text(message, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(24.dp))
}

/** Records an installment with chosen amount and date; an existing record can also be removed. */
@Composable
internal fun PaymentDialog(
    installment: Installment,
    payment: Payment?,
    onConfirm: (amount: Double, date: LocalDate) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var amountText by rememberSaveable { mutableStateOf(Format.amountInput(payment?.amount ?: installment.amount)) }
    var dateEpochDay by rememberSaveable { mutableStateOf((payment?.paidOn ?: LocalDate.now()).toEpochDay()) }
    val date = LocalDate.ofEpochDay(dateEpochDay)
    val amount = Format.parseAmount(amountText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.payment_title, installment.number, Format.date(installment.dueDate))) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(stringResource(R.string.amount_paid, Format.currencySymbol())) },
                    supportingText = {
                        if (amount != null && amount > 0 && amount < installment.amount) {
                            Text(stringResource(R.string.partial_payment_notice))
                        } else if (amount != null && amount > installment.amount) {
                            Text(stringResource(R.string.excess_notice))
                        }
                    },
                    singleLine = true,
                    isError = amountText.isNotBlank() && amount == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("amount"),
                )
                DateField(date = date, onDateChange = { dateEpochDay = it.toEpochDay() }, label = stringResource(R.string.payment_date), tag = "date")
            }
        },
        confirmButton = {
            TextButton(
                enabled = amount != null && amount > 0,
                onClick = { if (amount != null) onConfirm(amount, date) },
                modifier = Modifier.testTag("confirm"),
            ) { Text(stringResource(R.string.confirm)) }
        },
        dismissButton = {
            if (payment != null) {
                TextButton(onClick = onRemove, modifier = Modifier.testTag("remove")) {
                    Text(stringResource(R.string.remove_payment))
                }
            } else {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}
