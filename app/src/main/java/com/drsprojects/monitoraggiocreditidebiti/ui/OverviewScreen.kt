package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Analytics
import com.drsprojects.monitoraggiocreditidebiti.domain.DueItem
import com.drsprojects.monitoraggiocreditidebiti.domain.Overview
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewScreen(
    positions: List<Position>,
    payments: List<Payment>,
    incomes: List<Income>,
    onSaveIncome: (Income) -> Unit,
    onDeleteIncome: (Income) -> Unit,
    today: LocalDate,
    onOpen: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val overview = remember(positions, payments, today) { Analytics.overview(positions, payments, today) }
    val load = remember(positions, payments, incomes, today) {
        Analytics.incomeLoad(positions, payments, incomes, today)
    }

    val flow = remember(positions, payments, today) { Analytics.monthlyFlow(positions, payments, today) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.overview)) },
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
            item { NetBalance(overview) }
            item { Comparison(overview) }
            item { IncomeCard(load, incomes, onSaveIncome, onDeleteIncome) }
            item { MonthTiles(overview) }
            if (flow.any { it.toPay > 0 || it.toReceive > 0 }) {
                item {
                    Card(
                        Modifier.fillMaxWidth().testTag("monthly-chart"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.chart_title_monthly), style = MaterialTheme.typography.titleSmall)
                            MonthlyFlowChart(flow)
                        }
                    }
                }
            }
            item { Text(stringResource(R.string.upcoming_due_dates), style = MaterialTheme.typography.titleMedium) }
            if (overview.upcoming.isEmpty()) {
                item { Text(stringResource(R.string.no_open_installments)) }
            }
            items(overview.upcoming, key = { "${it.position.id}-${it.installment.number}" }) { item ->
                DueRow(item, today, onClick = { onOpen(item.position.id) })
            }
        }
    }
}

@Composable
private fun NetBalance(overview: Overview) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(heroBrush())
            .padding(20.dp),
    ) {
        Text(stringResource(R.string.net_balance), style = MaterialTheme.typography.labelLarge, color = colors.onPrimary)
        AmountText(Format.money(overview.netBalance), MaterialTheme.typography.displaySmall, colors.onPrimary)
    }
}

/** Proportional bars of outstanding debts and credits. */
@Composable
private fun Comparison(overview: Overview) {
    val max = maxOf(overview.outstandingDebts, overview.outstandingCredits, 1.0)
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Bar(
                stringResource(R.string.debts),
                overview.outstandingDebts,
                (overview.outstandingDebts / max).toFloat(),
                MaterialTheme.colorScheme.error,
            )
            Bar(
                stringResource(R.string.credits),
                overview.outstandingCredits,
                (overview.outstandingCredits / max).toFloat(),
                MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun Bar(label: String, value: Double, fraction: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SideBySide(
            Modifier.fillMaxWidth(),
            minStartFraction = 0.3f,
            start = { Text(label, style = MaterialTheme.typography.bodyMedium) },
            end = { Text(Format.money(value), style = MaterialTheme.typography.titleSmall) },
        )
        Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant)) {
            Box(Modifier.fillMaxWidth(fraction).height(10.dp).clip(CircleShape).background(color))
        }
    }
}

/**
 * The two amounts of the month, side by side; one under the other when half the width cannot hold
 * an amount at the chosen text size (an amount must never break in the middle).
 */
@Composable
private fun MonthTiles(overview: Overview) {
    BoxWithConstraints {
        val pay = stringResource(R.string.due_this_month)
        val receive = stringResource(R.string.collect_this_month)
        if (maxWidth / LocalDensity.current.fontScale >= 300.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile(pay, overview.toPayThisMonth, Modifier.weight(1f))
                Tile(receive, overview.toReceiveThisMonth, Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile(pay, overview.toPayThisMonth, Modifier.fillMaxWidth(), minTitleLines = 1)
                Tile(receive, overview.toReceiveThisMonth, Modifier.fillMaxWidth(), minTitleLines = 1)
            }
        }
    }
}

@Composable
private fun Tile(title: String, value: Double, modifier: Modifier, minTitleLines: Int = 2) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, minLines = minTitleLines)
            Text(Format.money(value), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun DueRow(item: DueItem, today: LocalDate, onClick: () -> Unit) {
    val overdue = item.installment.dueDate.isBefore(today)
    val debt = item.position.type == PositionType.DEBT
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (overdue) colors.errorContainer else colors.surfaceContainer),
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(item.position.category.icon(), contentDescription = null)
            SideBySide(
                Modifier.weight(1f),
                start = {
                    Column {
                        Text(item.position.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(
                                if (debt) R.string.to_pay_on else R.string.to_receive_on,
                                Format.date(item.installment.dueDate),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                },
                end = { Text(Format.money(item.installment.amount), style = MaterialTheme.typography.titleMedium) },
            )
        }
    }
}
