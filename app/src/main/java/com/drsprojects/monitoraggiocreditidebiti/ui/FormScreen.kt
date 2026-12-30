package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Surface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import com.composables.icons.lucide.BellRing
import com.composables.icons.lucide.Lucide
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Category
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.domain.Counterparties
import com.drsprojects.monitoraggiocreditidebiti.domain.Term
import com.drsprojects.monitoraggiocreditidebiti.domain.TermUnit
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScreen(
    type: PositionType,
    id: Long,
    vm: LedgerViewModel,
    onDone: () -> Unit,
) {
    val existing by remember(id) {
        if (id == 0L) flowOf<Position?>(null) else vm.observePosition(id)
    }.collectAsStateWithLifecycle(initialValue = null)

    val records by remember(id) {
        if (id == 0L) flowOf(emptyList()) else vm.observeRecords(id)
    }.collectAsStateWithLifecycle(initialValue = null)

    val positions by vm.positions.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val counterpartyPrefs = remember { CounterpartyPreferences(context) }
    var hiddenNames by remember { mutableStateOf(counterpartyPrefs.hidden()) }
    val knownCounterparties = remember(positions, hiddenNames) {
        Counterparties.known(positions.orEmpty().map { it.counterparty })
            .filter { Counterparties.key(it) !in hiddenNames }
    }

    if (id != 0L && (existing == null || records == null)) {
        Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.loading)) }) }) { padding ->
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    } else {
        FormContent(
            type = type,
            existing = existing,
            onSave = { position ->
                // A name typed again becomes a suggestion again.
                counterpartyPrefs.unhide(position.counterparty)
                vm.save(position)
            },
            onBack = onDone,
            records = records.orEmpty(),
            knownCounterparties = knownCounterparties,
            onForgetCounterparty = {
                counterpartyPrefs.hide(it)
                hiddenNames = counterpartyPrefs.hidden()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun FormContent(
    type: PositionType,
    existing: Position?,
    onSave: (Position) -> Unit,
    onBack: () -> Unit,
    records: List<Payment> = emptyList(),
    knownCounterparties: List<String> = emptyList(),
    onForgetCounterparty: (String) -> Unit = {},
) {
    val isDebt = type == PositionType.DEBT
    val initialTerm = existing?.let { Term.fromMonths(it.termMonths) }
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var counterparty by rememberSaveable { mutableStateOf(existing?.counterparty ?: "") }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: Category.OTHER) }
    var principal by rememberSaveable {
        mutableStateOf(existing?.let { Format.amountInput(it.principal) } ?: "")
    }
    var annualRate by rememberSaveable {
        mutableStateOf(existing?.let { Format.numberInput(it.annualRate) } ?: "")
    }
    var termText by rememberSaveable { mutableStateOf(initialTerm?.first?.toString() ?: "") }
    var unit by rememberSaveable { mutableStateOf(initialTerm?.second ?: TermUnit.YEARS) }
    var upfrontFees by rememberSaveable {
        mutableStateOf(existing?.upfrontFees?.takeIf { it > 0 }?.let(Format::amountInput) ?: "")
    }
    var installmentFee by rememberSaveable {
        mutableStateOf(existing?.installmentFee?.takeIf { it > 0 }?.let(Format::amountInput) ?: "")
    }
    // Store dates as epoch days (Long) so they can be saved in the bundle.
    // The first installment is the date that matters. The disbursement date is optional: it only
    // refines the APRC, and otherwise is taken as one month before the first installment.
    var firstDueEpochDay by rememberSaveable {
        mutableStateOf(
            (existing?.firstDueDate ?: existing?.startDate?.plusMonths(1) ?: LocalDate.now().plusMonths(1))
                .toEpochDay(),
        )
    }
    var useDisbursementDate by rememberSaveable {
        mutableStateOf(
            existing != null &&
                existing.startDate != LocalDate.ofEpochDay(firstDueEpochDay).minusMonths(1),
        )
    }
    var startEpochDay by rememberSaveable {
        mutableStateOf(
            (existing?.startDate ?: LocalDate.ofEpochDay(firstDueEpochDay).minusMonths(1)).toEpochDay(),
        )
    }
    var notes by rememberSaveable { mutableStateOf(existing?.notes ?: "") }
    var autoPay by rememberSaveable { mutableStateOf(existing?.autoPay ?: false) }
    // null = the app setting, empty = off. Kept as a mask so that it survives rotation.
    var reminderMask by rememberSaveable { mutableStateOf(existing?.reminderMask) }
    val reminderLeads = Position.leadsOf(reminderMask)
    var showSchedule by rememberSaveable { mutableStateOf(false) }
    var step by rememberSaveable { mutableStateOf(0) }
    // Prevent a double tap on Save from creating two positions.
    var saving by remember { mutableStateOf(false) }
    // If the save fails the form stays open: Save must work again.
    LaunchedEffect(saving) {
        if (saving) {
            delay(2_000)
            saving = false
        }
    }

    val principalAmount = Format.parseAmount(principal)?.takeIf { it > 0 }
    val rateValue = Format.parseRate(annualRate)
    val termValue = termText.trim().toIntOrNull()
    val termMonths = termValue?.let { Term.validMonths(it, unit) }
    val upfrontFeesAmount = if (upfrontFees.isBlank()) 0.0 else Format.parseAmount(upfrontFees)
    val installmentFeeAmount = if (installmentFee.isBlank()) 0.0 else Format.parseAmount(installmentFee)
    val firstDueDate = LocalDate.ofEpochDay(firstDueEpochDay)
    val startDate = if (useDisbursementDate) LocalDate.ofEpochDay(startEpochDay) else firstDueDate.minusMonths(1)
    // The entries made before version 1.2.0 have no date of their own for the first installment: it is due one month
    // after the disbursement. It stays so until the dates change: once stored, a 31st that February shortens to the
    // 28th would move all the following installments to the 28th.
    val impliedFirstDueDate = existing?.takeIf { it.firstDueDate == null && it.startDate == startDate }
        ?.let { Amortization.dueDate(it, 1) }
    // The first installment may fall on the disbursement date, but not before it.
    val validFirstDueDate = !firstDueDate.isBefore(startDate)

    // Build the draft from valid numeric fields for the preview, schedule, and save action.
    val draft = if (principalAmount != null && rateValue != null && termMonths != null &&
        upfrontFeesAmount != null && installmentFeeAmount != null && validFirstDueDate
    ) {
        Position(
            id = existing?.id ?: 0L,
            type = type,
            name = name.trim(),
            counterparty = counterparty.trim(),
            principal = principalAmount,
            annualRate = rateValue,
            termMonths = termMonths,
            startDate = startDate,
            notes = notes.trim(),
            autoPay = autoPay,
            category = category,
            firstDueDate = firstDueDate.takeUnless { it == impliedFirstDueDate },
            upfrontFees = upfrontFeesAmount,
            installmentFee = installmentFeeAmount,
            rateChanges = existing?.rateChanges.orEmpty(),
            prepayments = existing?.prepayments.orEmpty(),
            archived = existing?.archived ?: false,
            reminderMask = reminderMask,
        )
    } else {
        null
    }

    // Enable Save only when all required data is present and valid.
    // What is missing in each step, so that Next only unlocks when the step is complete.
    val missingByStep = listOf(
        buildList { if (name.isBlank()) add(R.string.missing_name) },
        buildList {
            if (principalAmount == null) add(R.string.missing_amount)
            if (rateValue == null) add(R.string.missing_rate)
            if (termMonths == null) add(R.string.missing_term)
            if (upfrontFeesAmount == null || installmentFeeAmount == null) add(R.string.missing_fees)
        },
        buildList { if (!validFirstDueDate) add(R.string.missing_first_installment) },
        emptyList(),
    )
    val lastStep = missingByStep.lastIndex
    val missingFields = missingByStep[step]
    val isValid = missingByStep.all { it.isEmpty() } && draft != null
    val stepTitles = listOf(R.string.details, R.string.terms, R.string.dates_and_notes, R.string.form_step_options)

    val scrollState = rememberScrollState()
    val reducedMotion = rememberReducedMotion()
    // Every step starts from the top.
    LaunchedEffect(step) { scrollState.scrollTo(0) }

    // Leaving asks first when something would be lost: what is in the form now is not what it was opened with.
    val entered = listOf(
        name, counterparty, category, principal, annualRate, termText, unit, upfrontFees, installmentFee,
        firstDueEpochDay, startDate.toEpochDay(), notes, autoPay, reminderMask,
    )
    val openedWith = rememberSaveable { entered }
    val changed = entered != openedWith
    var confirmLeaving by rememberSaveable { mutableStateOf(false) }
    // Back goes to the previous step before leaving the form.
    BackHandler(enabled = step > 0 || changed) { if (step > 0) step-- else confirmLeaving = true }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            when {
                                existing != null -> R.string.edit
                                isDebt -> R.string.new_debt
                                else -> R.string.new_credit
                            },
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { if (changed) confirmLeaving = true else onBack() },
                        modifier = Modifier.testTag("leave-form"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    // The same edges as the fields above: with those of the navigation bar alone, in landscape the
                    // camera cutout moved the fields and not the buttons.
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (step > 0) {
                        OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f).testTag("step-back")) {
                            Text(stringResource(R.string.back))
                        }
                    }
                    if (step < lastStep) {
                        Button(
                            onClick = { step++ },
                            enabled = missingFields.isEmpty(),
                            modifier = Modifier.weight(1f).testTag("step-next"),
                        ) { Text(stringResource(R.string.next)) }
                    } else {
                        Button(
                            onClick = {
                                if (isValid && !saving) {
                                    saving = true
                                    onSave(draft)
                                }
                            },
                            enabled = isValid && !saving,
                            modifier = Modifier.weight(1f).testTag("save"),
                        ) { Text(stringResource(R.string.save)) }
                    }
                }
            }
        },
    ) { padding ->
        // Edge to edge the window no longer shrinks for the keyboard: without imePadding the focused
        // field could stay behind it.
        Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { (step + 1f) / (lastStep + 1) },
                    modifier = Modifier.fillMaxWidth().testTag("step-progress"),
                )
                Text(
                    stringResource(R.string.step_of, step + 1, lastStep + 1) + " · " + stringResource(stepTitles[step]),
                    style = MaterialTheme.typography.labelLarge,
                )
                if (step == 0) {
                    Text(
                        stringResource(R.string.required_fields),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (step == 0) FormSection(stringResource(R.string.details)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(if (isDebt) R.string.field_name else R.string.field_name_credit)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("name"),
                )
                CategoryPicker(category = category, type = type, onPick = { category = it })
                CounterpartyField(
                    value = counterparty,
                    onValueChange = { counterparty = it },
                    label = stringResource(if (isDebt) R.string.counterparty_debt else R.string.counterparty_credit),
                    knownNames = knownCounterparties,
                    onForget = onForgetCounterparty,
                )
            }

            if (step == 1) FormSection(stringResource(R.string.terms)) {
                NumberField(
                    value = principal,
                    onValueChange = { principal = it },
                    label = stringResource(if (isDebt) R.string.debt_amount else R.string.credit_amount, Format.currencySymbol()),
                    isError = principal.isNotBlank() && principalAmount == null,
                    tag = "principal",
                )
                NumberField(
                    value = annualRate,
                    onValueChange = { annualRate = it },
                    label = stringResource(R.string.field_nominal_rate),
                    isError = annualRate.isNotBlank() && rateValue == null,
                    tag = "tan",
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = termText,
                        onValueChange = { termText = it },
                        label = { Text(stringResource(R.string.field_term)) },
                        singleLine = true,
                        isError = termText.isNotBlank() && termMonths == null,
                        supportingText = {
                            if (termMonths != null) {
                                Text(pluralStringResource(R.plurals.total_months, termMonths, termMonths))
                            } else if (termText.isNotBlank()) {
                                Text(stringResource(R.string.max_term, Term.MAX_MONTHS))
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("term"),
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.weight(1f).segmentRow()) {
                        TermUnit.entries.forEachIndexed { index, option ->
                            SegmentedButton(
                                selected = unit == option,
                                onClick = { unit = option },
                                shape = SegmentedButtonDefaults.itemShape(index, TermUnit.entries.size),
                                modifier = Modifier.segment().testTag(if (option == TermUnit.YEARS) "unit-years" else "unit-months"),
                                label = { Text(stringResource(option.labelRes)) },
                            )
                        }
                    }
                }
                NumberField(
                    value = upfrontFees,
                    onValueChange = { upfrontFees = it },
                    label = stringResource(R.string.field_upfront_fees, Format.currencySymbol()),
                    isError = upfrontFeesAmount == null,
                    tag = "upfront-fees",
                )
                NumberField(
                    value = installmentFee,
                    onValueChange = { installmentFee = it },
                    label = stringResource(R.string.field_installment_fee, Format.currencySymbol()),
                    isError = installmentFeeAmount == null,
                    tag = "installment-fee",
                )
                InstallmentPreview(draft, onInfo = { showSchedule = true })
            }

            if (step == 2) FormSection(stringResource(R.string.dates_and_notes)) {
                DateField(
                    date = firstDueDate,
                    onDateChange = { firstDueEpochDay = it.toEpochDay() },
                    label = stringResource(R.string.field_first_installment),
                    tag = "first-installment-date",
                )
                SwitchRow(
                    title = stringResource(R.string.set_disbursement_date),
                    description = stringResource(R.string.set_disbursement_date_description),
                    checked = useDisbursementDate,
                    onCheckedChange = {
                        useDisbursementDate = it
                        if (it) startEpochDay = firstDueDate.minusMonths(1).toEpochDay()
                    },
                    tag = "disbursement-switch",
                )
                if (useDisbursementDate) {
                    DateField(
                        date = startDate,
                        onDateChange = { startEpochDay = it.toEpochDay() },
                        label = stringResource(R.string.field_disbursement_date),
                        tag = "disbursement-date",
                    )
                    if (!validFirstDueDate) {
                        Text(
                            stringResource(R.string.first_installment_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                val past = draft?.let { Amortization.assumedPastPayments(it, records, LocalDate.now(), existing) }
                SettledOnSaveNotice(past.orEmpty().size, isDebt)
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (step == 3) FormSection(stringResource(R.string.automation)) {
                SwitchRow(
                    title = stringResource(R.string.record_automatically),
                    description = stringResource(R.string.record_automatically_description),
                    checked = autoPay,
                    onCheckedChange = { autoPay = it },
                    tag = "auto-pay",
                )
                // Turned on for an entry that already exists, it settles at once the installments that are late.
                val late = draft?.takeIf { existing != null }?.let { Amortization.automaticPayments(it, records, LocalDate.now()) }
                SettledOnSaveNotice(late.orEmpty().size, isDebt)
            }

            if (step == 3) FormSection(stringResource(R.string.reminder)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Lucide.BellRing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        stringResource(R.string.loan_reminder_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ReminderChoice(selected = reminderLeads, onSelect = { reminderMask = Position.maskOf(it) })
            }

            if (missingFields.isNotEmpty()) {
                Text(
                    stringResource(R.string.missing_fields, missingFields.map { stringResource(it) }.joinToString(", ")),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        val scope = rememberCoroutineScope()
        AnimatedVisibility(
            // Not while typing: just above the keyboard it covered the field being written in.
            visible = scrollState.canScrollForward && !WindowInsets.isImeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
        ) {
            ScrollHint(animate = !reducedMotion, onClick = { scope.launch { scrollState.animateScrollTo(scrollState.maxValue) } })
        }
        }
    }

    if (showSchedule && draft != null) {
        ScheduleDialog(position = draft, onClose = { showSchedule = false })
    }

    if (confirmLeaving) {
        ConfirmDialog(
            title = stringResource(R.string.leave_form_title),
            text = stringResource(R.string.leave_form_text),
            confirmLabel = stringResource(R.string.leave),
            onConfirm = onBack,
            onDismiss = { confirmLeaving = false },
            tag = "confirm-leave",
        )
    }
}

/** Says how many past installments saving the form marks as paid (or received). */
@Composable
private fun SettledOnSaveNotice(count: Int, isDebt: Boolean) {
    if (count == 0) return
    Text(
        pluralStringResource(
            if (isDebt) R.plurals.past_installments_paid else R.plurals.past_installments_received,
            count,
            count,
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("settled-on-save"),
    )
}

/** Pill with a bouncing arrow telling the user that more fields are below. */
@Composable
private fun ScrollHint(animate: Boolean, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "scroll-hint")
    val animated by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "bounce",
    )
    val bounce = if (animate) animated else 0f
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 4.dp,
        modifier = Modifier.testTag("scroll-hint"),
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.scroll_for_more), style = MaterialTheme.typography.labelLarge)
            Icon(
                Icons.Default.ArrowDropDown,
                contentDescription = null,
                modifier = Modifier.size(32.dp).offset(y = bounce.dp),
            )
        }
    }
}

/** Form section with a colored title inside a rounded card. */
@Composable
private fun FormSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean,
    tag: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

@Composable
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    ToggleRow(title, checked, onCheckedChange, tag, description = description)
}

/** Estimated installment summary in the terms section. */
@Composable
private fun InstallmentPreview(draft: Position?, onInfo: () -> Unit) {
    val schedule = remember(draft) { draft?.let(Amortization::schedule).orEmpty() }
    val aprc = remember(draft) { draft?.let(Amortization::aprc) }
    val color = MaterialTheme.colorScheme.onPrimaryContainer
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (schedule.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.estimated_installment, Format.money(schedule.first().amount)),
                        style = MaterialTheme.typography.titleSmall,
                        color = color,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onInfo, modifier = Modifier.testTag("schedule-info")) {
                        Icon(Icons.Default.Info, contentDescription = stringResource(R.string.schedule_info), tint = color)
                    }
                }
                Text(
                    stringResource(R.string.total_installments, Format.money(schedule.sumOf { it.amount })),
                    style = MaterialTheme.typography.bodyMedium,
                    color = color,
                )
                if (aprc != null) {
                    Text(
                        stringResource(R.string.aprc_value, Format.percent(aprc)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = color,
                    )
                }
            } else {
                Text(
                    stringResource(R.string.fill_form_for_estimate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = color,
                )
            }
            Text(
                stringResource(R.string.calculation_note),
                style = MaterialTheme.typography.bodySmall,
                color = color,
            )
        }
    }
}
