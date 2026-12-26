package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Repeat
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.ListFilter
import com.composables.icons.lucide.ChartPie
import com.composables.icons.lucide.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Category
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.domain.Analytics
import com.drsprojects.monitoraggiocreditidebiti.domain.Pending
import com.drsprojects.monitoraggiocreditidebiti.domain.PositionOrder
import com.drsprojects.monitoraggiocreditidebiti.domain.PositionSummary
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    type: PositionType,
    positions: List<Position>,
    payments: List<Payment>,
    today: LocalDate,
    onOpen: (Long) -> Unit,
    onNew: () -> Unit,
    onTypeChange: (PositionType) -> Unit,
    onSettings: () -> Unit,
    onOverview: () -> Unit,
    onArchive: () -> Unit,
    onSubscriptions: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<Category?>(null) }
    var showClosed by rememberSaveable { mutableStateOf(false) }
    var overdueOnly by rememberSaveable { mutableStateOf(false) }
    var order by rememberSaveable { mutableStateOf(PositionOrder.NEXT_DUE) }
    // Typing in the search field recomposes this screen at every key: the schedules are computed only
    // when the data changes.
    val ofType = remember(positions, type) { positions.filter { it.type == type && !it.archived } }
    val summaries = remember(ofType, payments, today) {
        val paymentsByPosition = payments.groupBy { it.positionId }
        ofType.associateWith { Amortization.summarize(it, paymentsByPosition[it.id].orEmpty(), today) }
    }
    val open = remember(summaries) { summaries.values.filter { !it.isClosed } }
    val freeOn = remember(open, today) { Analytics.freeOn(open, today) }
    val visible = remember(ofType, summaries, query, category, showClosed, overdueOnly, order) {
        Analytics.sort(
            Analytics.filter(ofType, query, category)
                .filter { summaries.getValue(it).isClosed == showClosed }
                .filter { !overdueOnly || summaries.getValue(it).overdueCount > 0 },
            summaries,
            order,
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.list_title), style = MaterialTheme.typography.titleLarge) },
                actions = { MainMenu(onOverview, onSubscriptions, onArchive, onSettings) },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNew) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.new_position))
            }
        },
    ) { padding ->
        LazyColumn(
            // Edge to edge the window no longer shrinks for the keyboard: without imePadding the search
            // field stayed behind it while typing.
            modifier = Modifier.padding(padding).consumeWindowInsets(padding).imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { TypeSelector(type, onTypeChange) }
            item {
                SummaryPanel(
                    type = type,
                    balance = open.sumOf { it.balance },
                    monthly = open.sumOf { it.currentInstallment },
                    overdue = open.sumOf { it.overdueCount },
                    openCount = open.size,
                    freeOn = freeOn,
                )
            }
            if (ofType.isNotEmpty()) {
                item {
                    Filters(
                        query = query,
                        onQueryChange = { query = it },
                        categories = ofType.map { it.category }.distinct(),
                        category = category,
                        onCategoryChange = { category = it },
                        showClosed = showClosed,
                        onShowClosedChange = { showClosed = it },
                        closedCount = ofType.size - open.size,
                        overdueOnly = overdueOnly,
                        onOverdueOnlyChange = { overdueOnly = it },
                        hasOverdue = open.any { it.overdueCount > 0 },
                        order = order,
                        onOrderChange = { order = it },
                    )
                }
            }
            if (ofType.isEmpty()) {
                item { EmptyList(type) }
            } else if (visible.isEmpty()) {
                item { Text(stringResource(R.string.no_results), Modifier.padding(16.dp)) }
            }
            items(visible, key = { it.id }) { position ->
                PositionCard(position, summaries.getValue(position), today, onClick = { onOpen(position.id) })
            }
        }
    }
}

/** Overflow menu in the top bar. */
@Composable
private fun MainMenu(
    onOverview: () -> Unit,
    onSubscriptions: () -> Unit,
    onArchive: () -> Unit,
    onSettings: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    fun choose(action: () -> Unit) {
        expanded = false
        action()
    }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.testTag("menu")) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.overview)) },
                leadingIcon = { Icon(Lucide.ChartPie, contentDescription = null) },
                onClick = { choose(onOverview) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.subscriptions)) },
                leadingIcon = { Icon(Lucide.Repeat, contentDescription = null) },
                onClick = { choose(onSubscriptions) },
                modifier = Modifier.testTag("menu-subscriptions"),
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.archive)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_archive), contentDescription = null) },
                onClick = { choose(onArchive) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.settings)) },
                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                onClick = { choose(onSettings) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.about)) },
                leadingIcon = { Icon(Lucide.Info, contentDescription = null) },
                onClick = { choose { showAbout = true } },
                modifier = Modifier.testTag("menu-about"),
            )
        }
    }
    if (showAbout) AboutDialog(onClose = { showAbout = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeSelector(type: PositionType, onTypeChange: (PositionType) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().segmentRow()) {
        PositionType.entries.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == type,
                onClick = { onTypeChange(option) },
                shape = SegmentedButtonDefaults.itemShape(index, PositionType.entries.size),
                modifier = Modifier.segment(),
                label = { Text(stringResource(if (option == PositionType.DEBT) R.string.debts else R.string.credits)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryPanel(
    type: PositionType,
    balance: Double,
    monthly: Double,
    overdue: Int,
    openCount: Int,
    freeOn: LocalDate?,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(heroBrush())
            .padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val title = if (type == PositionType.DEBT) R.string.outstanding_debts else R.string.outstanding_credits
            Text(
                stringResource(title),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onPrimary.copy(alpha = 0.85f),
            )
            AmountText(Format.money(balance), MaterialTheme.typography.displaySmall, colors.onPrimary)
            if (freeOn != null) {
                // The goal of the whole ledger: the day it is over, right under the amount that is left.
                val whenText = Format.monthYear(freeOn)
                Text(
                    stringResource(
                        if (type == PositionType.DEBT) R.string.debt_free_on else R.string.all_received_on,
                        whenText,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onPrimary,
                    modifier = Modifier.testTag("free-on"),
                )
            }
            // Wraps: with large text or a narrow screen the second pill goes to the next line instead of
            // being squeezed to a sliver (which stretched the whole panel off the screen).
            // Nothing open: "0.00 per month" and "0 open" tell nothing, so no pills at all.
            if (openCount > 0 || overdue > 0) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Pill(Icons.Default.DateRange, stringResource(R.string.per_month, Format.money(monthly)))
                    // The warning sign only for late installments: next to the open count it raised a
                    // false alarm.
                    if (overdue > 0) {
                        Pill(Icons.Default.Warning, overdueLabel(overdue))
                    } else {
                        Pill(Icons.AutoMirrored.Filled.List, pluralStringResource(R.plurals.open, openCount, openCount))
                    }
                }
            }
        }
    }
}

@Composable
private fun Pill(icon: ImageVector, text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.onPrimary.copy(alpha = 0.18f), shape = CircleShape) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, color = colors.onPrimary)
        }
    }
}

@Composable
private fun PositionCard(position: Position, summary: PositionSummary, today: LocalDate, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(colors.primaryContainer),
                    ) {
                        // The category is written right next to it: TalkBack must not read it twice.
                        Icon(position.category.icon(), contentDescription = null, tint = colors.onPrimaryContainer)
                    }
                    // The same dot as on the app icon and in the detail: amber when due today, redder every day late.
                    val daysLate = summary.nextInstallment?.let { ChronoUnit.DAYS.between(it.dueDate, today).toInt() }
                    if (!position.archived && daysLate != null && daysLate >= 0) {
                        val description = if (daysLate == 0) {
                            stringResource(R.string.pending_due_today)
                        } else {
                            pluralStringResource(R.plurals.days_late, daysLate, daysLate)
                        }
                        Box(
                            Modifier.align(Alignment.TopEnd)
                                .size(14.dp)
                                .border(2.dp, colors.surfaceContainer, CircleShape)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(Color(Pending.color(daysLate)))
                                .semantics { contentDescription = description }
                                .testTag("due-dot"),
                        )
                    }
                }
                SideBySide(
                    Modifier.weight(1f),
                    start = {
                        Column {
                            Text(position.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                joinParts(stringResource(position.category.labelRes), position.counterparty),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    },
                    end = {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(Format.money(summary.balance), style = MaterialTheme.typography.titleMedium, color = colors.primary)
                            Text(
                                stringResource(R.string.installment_amount, Format.money(summary.currentInstallment)),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    },
                )
            }
            LinearProgressIndicator(
                progress = { if (summary.totalCount == 0) 0f else summary.paidCount.toFloat() / summary.totalCount },
                modifier = Modifier.fillMaxWidth(),
            )
            SideBySide(
                Modifier.fillMaxWidth(),
                minStartFraction = 0.4f,
                start = {
                    Text(
                        stringResource(R.string.installments_paid, summary.paidCount, summary.totalCount),
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                end = {
                    if (summary.overdueCount > 0) {
                        Text(overdueLabel(summary.overdueCount), style = MaterialTheme.typography.bodySmall, color = colors.error)
                    } else {
                        summary.nextInstallment?.let {
                            Text(
                                stringResource(R.string.next_due_on, Format.date(it.dueDate)),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
        }
    }
}

/** Search field with two icon buttons next to it: one opens the filters, the other the sort order. */
@Composable
private fun Filters(
    query: String,
    onQueryChange: (String) -> Unit,
    categories: List<Category>,
    category: Category?,
    onCategoryChange: (Category?) -> Unit,
    showClosed: Boolean,
    onShowClosedChange: (Boolean) -> Unit,
    closedCount: Int,
    overdueOnly: Boolean,
    onOverdueOnlyChange: (Boolean) -> Unit,
    hasOverdue: Boolean,
    order: PositionOrder,
    onOrderChange: (PositionOrder) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.search), maxLines = 1) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier.weight(1f).testTag("search"),
        )
        FilterMenu(
            categories = categories,
            category = category,
            onCategoryChange = onCategoryChange,
            showClosed = showClosed,
            onShowClosedChange = onShowClosedChange,
            closedCount = closedCount,
            overdueOnly = overdueOnly,
            onOverdueOnlyChange = onOverdueOnlyChange,
            hasOverdue = hasOverdue,
        )
        SortMenu(order, onOrderChange)
    }
}

/**
 * Filter button: a badge counts the filters in use. Only the filters that can change something are
 * offered, and the button is hidden when there are none.
 */
@Composable
private fun FilterMenu(
    categories: List<Category>,
    category: Category?,
    onCategoryChange: (Category?) -> Unit,
    showClosed: Boolean,
    onShowClosedChange: (Boolean) -> Unit,
    closedCount: Int,
    overdueOnly: Boolean,
    onOverdueOnlyChange: (Boolean) -> Unit,
    hasOverdue: Boolean,
) {
    val hasClosedOption = closedCount > 0 || showClosed
    val hasOverdueOption = hasOverdue || overdueOnly
    val hasCategoryOptions = categories.size > 1 || category != null
    if (!hasClosedOption && !hasOverdueOption && !hasCategoryOptions) return

    var expanded by remember { mutableStateOf(false) }
    val activeCount = listOf(showClosed, overdueOnly, category != null).count { it }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.testTag("filter")) {
            BadgedBox(badge = { if (activeCount > 0) Badge { Text(activeCount.toString()) } }) {
                Icon(Lucide.ListFilter, contentDescription = stringResource(R.string.filter))
            }
        }
        // The menu stays open while toggling, so that several filters can be combined.
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (hasClosedOption) {
                ChoiceItem(stringResource(R.string.closed, closedCount), showClosed, "closed") {
                    onShowClosedChange(!showClosed)
                }
            }
            if (hasOverdueOption) {
                ChoiceItem(stringResource(R.string.filter_overdue), overdueOnly, "overdue-only") {
                    onOverdueOnlyChange(!overdueOnly)
                }
            }
            if (hasCategoryOptions) {
                if (hasClosedOption || hasOverdueOption) HorizontalDivider()
                categories.forEach { option ->
                    ChoiceItem(stringResource(option.labelRes), category == option, "filter-category-${option.name}") {
                        onCategoryChange(if (category == option) null else option)
                    }
                }
            }
            if (activeCount > 0) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.clear_filters)) },
                    onClick = {
                        onShowClosedChange(false)
                        onOverdueOnlyChange(false)
                        onCategoryChange(null)
                        expanded = false
                    },
                    modifier = Modifier.testTag("clear-filters"),
                )
            }
        }
    }
}

/** Sort button: the menu lists the orders and marks the one in use. */
@Composable
private fun SortMenu(order: PositionOrder, onOrderChange: (PositionOrder) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.testTag("sort")) {
            Icon(Lucide.ArrowUpDown, contentDescription = stringResource(R.string.sort_by))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PositionOrder.entries.forEach { option ->
                ChoiceItem(stringResource(option.labelRes), order == option, "order-${option.name}") {
                    onOrderChange(option)
                    expanded = false
                }
            }
        }
    }
}

/** Menu entry that shows a check mark while it is selected. */
@Composable
private fun ChoiceItem(text: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text) },
        trailingIcon = {
            if (selected) Icon(Icons.Default.Check, contentDescription = stringResource(R.string.option_selected))
        },
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    )
}

@Composable
private fun overdueLabel(count: Int): String = pluralStringResource(R.plurals.overdue, count, count)

@Composable
private fun EmptyList(type: PositionType) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(if (type == PositionType.DEBT) R.string.no_debts else R.string.no_credits),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.tap_plus),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
