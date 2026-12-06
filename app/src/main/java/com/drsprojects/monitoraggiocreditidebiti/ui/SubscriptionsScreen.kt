package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.BillingUnit
import com.drsprojects.monitoraggiocreditidebiti.data.Subscription
import com.drsprojects.monitoraggiocreditidebiti.domain.Subscriptions
import java.time.LocalDate

/** "Every 3 months", "Every year"... */
@Composable
private fun periodLabel(count: Int, unit: BillingUnit): String {
    val resources = LocalContext.current.resources
    val plural = when (unit) {
        BillingUnit.WEEK -> R.plurals.period_every_weeks
        BillingUnit.MONTH -> R.plurals.period_every_months
        BillingUnit.YEAR -> R.plurals.period_every_years
    }
    return resources.getQuantityString(plural, count, count)
}

@Composable
private fun daysLabel(days: Int): String =
    if (days == 0) {
        stringResource(R.string.subscription_today)
    } else {
        LocalContext.current.resources.getQuantityString(R.plurals.subscription_in_days, days, days)
    }

/** Recurring subscriptions with their next renewal and the cost they add up to. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
    subscriptions: List<Subscription>,
    today: LocalDate,
    onSave: (Subscription) -> Unit,
    onDelete: (Subscription) -> Unit,
    onBack: () -> Unit,
) {
    // null = closed, a subscription with id 0 = new one.
    var editing by rememberSaveable(stateSaver = SubscriptionSaver) { mutableStateOf<Subscription?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val sorted = Subscriptions.sorted(subscriptions, today)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.subscriptions)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = Subscription(
                        name = "",
                        amount = 0.0,
                        periodCount = 1,
                        periodUnit = BillingUnit.MONTH,
                        renewalDate = today,
                        notes = "",
                    )
                },
                modifier = Modifier.testTag("add-subscription"),
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.subscription_new))
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (sorted.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.subscriptions_empty),
                        Modifier.padding(8.dp).testTag("subscriptions-empty"),
                    )
                }
            } else {
                item { TotalCard(sorted) }
            }
            items(sorted, key = { it.id }) { subscription ->
                SubscriptionCard(subscription, today, onClick = { editing = subscription })
            }
        }
    }

    editing?.let { subscription ->
        SubscriptionDialog(
            initial = subscription,
            onSave = {
                onSave(it)
                editing = null
            },
            onDelete = { confirmDelete = true },
            onClose = { editing = null },
        )
        if (confirmDelete) {
            ConfirmDialog(
                title = stringResource(R.string.subscription_delete_title),
                text = stringResource(R.string.subscription_delete_text, subscription.name),
                confirmLabel = stringResource(R.string.delete),
                onConfirm = {
                    onDelete(subscription)
                    confirmDelete = false
                    editing = null
                },
                onDismiss = { confirmDelete = false },
                tag = "confirm-subscription",
            )
        }
    }
}

@Composable
private fun TotalCard(subscriptions: List<Subscription>) {
    val monthly = subscriptions.sumOf { Subscriptions.monthlyCost(it) }
    val colors = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.subscription_total_title), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.subscription_total_month, Format.money(monthly)),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.testTag("subscriptions-total-month"),
            )
            Text(
                stringResource(R.string.subscription_total_year, Format.money(monthly * 12)),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SubscriptionCard(subscription: Subscription, today: LocalDate, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val next = Subscriptions.nextRenewal(subscription, today)
    val days = Subscriptions.daysUntilRenewal(subscription, today)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("subscription-${subscription.id}"),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(subscription.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    periodLabel(subscription.periodCount, subscription.periodUnit),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    stringResource(R.string.subscription_renews, Format.date(next), daysLabel(days)),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(Format.money(subscription.amount), style = MaterialTheme.typography.titleMedium)
                // The monthly equivalent only helps when the period is not already a month.
                if (subscription.periodUnit != BillingUnit.MONTH || subscription.periodCount != 1) {
                    Text(
                        stringResource(R.string.subscription_equivalent, Format.money(Subscriptions.monthlyCost(subscription))),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private data class Preset(val labelRes: Int, val count: Int, val unit: BillingUnit)

private val Presets = listOf(
    Preset(R.string.preset_weekly, 1, BillingUnit.WEEK),
    Preset(R.string.preset_monthly, 1, BillingUnit.MONTH),
    Preset(R.string.preset_quarterly, 3, BillingUnit.MONTH),
    Preset(R.string.preset_half_yearly, 6, BillingUnit.MONTH),
    Preset(R.string.preset_yearly, 1, BillingUnit.YEAR),
)

/** Form to add a subscription or edit/delete an existing one (the one with id 0 is new). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionDialog(
    initial: Subscription,
    onSave: (Subscription) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val isNew = initial.id == 0L
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var amountText by rememberSaveable { mutableStateOf(if (isNew) "" else Format.amountInput(initial.amount)) }
    var countText by rememberSaveable { mutableStateOf(initial.periodCount.toString()) }
    var unit by rememberSaveable { mutableStateOf(initial.periodUnit) }
    var renewalEpochDay by rememberSaveable { mutableStateOf(initial.renewalDate.toEpochDay()) }

    val amount = Format.parseAmount(amountText)?.takeIf { it > 0 }
    val count = countText.toIntOrNull()?.takeIf { it in 1..Backup.MAX_PERIOD_COUNT }
    val valid = name.isNotBlank() && amount != null && count != null

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(if (isNew) R.string.subscription_new else R.string.subscription_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.subscription_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("subscription-name"),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(stringResource(R.string.subscription_amount)) },
                    singleLine = true,
                    isError = amountText.isNotBlank() && amount == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("subscription-amount"),
                )
                Text(stringResource(R.string.subscription_every), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Presets.forEach { preset ->
                        FilterChip(
                            selected = count == preset.count && unit == preset.unit,
                            onClick = {
                                countText = preset.count.toString()
                                unit = preset.unit
                            },
                            label = { Text(stringResource(preset.labelRes)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it.filter(Char::isDigit).take(3) },
                    label = { Text(periodLabel(count ?: 1, unit)) },
                    singleLine = true,
                    isError = count == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("subscription-count"),
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    BillingUnit.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = unit == option,
                            onClick = { unit = option },
                            shape = SegmentedButtonDefaults.itemShape(index, BillingUnit.entries.size),
                            modifier = Modifier.testTag("subscription-unit-${option.name}"),
                        ) {
                            Text(
                                stringResource(
                                    when (option) {
                                        BillingUnit.WEEK -> R.string.period_unit_week
                                        BillingUnit.MONTH -> R.string.period_unit_month
                                        BillingUnit.YEAR -> R.string.period_unit_year
                                    },
                                ),
                            )
                        }
                    }
                }
                DateField(
                    date = LocalDate.ofEpochDay(renewalEpochDay),
                    onDateChange = { renewalEpochDay = it.toEpochDay() },
                    label = stringResource(R.string.subscription_renewal_date),
                    tag = "subscription-date",
                )
                Text(
                    stringResource(R.string.subscription_renewal_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!isNew) {
                    TextButton(onClick = onDelete, modifier = Modifier.testTag("subscription-delete")) {
                        Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    if (amount != null && count != null) {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                amount = amount,
                                periodCount = count,
                                periodUnit = unit,
                                renewalDate = LocalDate.ofEpochDay(renewalEpochDay),
                            ),
                        )
                    }
                },
                modifier = Modifier.testTag("subscription-save"),
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Keeps the open dialog across rotation. */
private val SubscriptionSaver = androidx.compose.runtime.saveable.listSaver<Subscription?, Any>(
    save = { s ->
        if (s == null) {
            emptyList()
        } else {
            listOf(s.id, s.name, s.amount, s.periodCount, s.periodUnit.name, s.renewalDate.toEpochDay(), s.notes)
        }
    },
    restore = { list ->
        if (list.isEmpty()) {
            null
        } else {
            Subscription(
                id = list[0] as Long,
                name = list[1] as String,
                amount = list[2] as Double,
                periodCount = list[3] as Int,
                periodUnit = BillingUnit.valueOf(list[4] as String),
                renewalDate = LocalDate.ofEpochDay(list[5] as Long),
                notes = list[6] as String,
            )
        }
    },
)
