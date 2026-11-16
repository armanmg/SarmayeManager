package ir.sarmaye.manager.ui.screens.investments

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.sarmaye.manager.data.local.entity.InvestmentWithDetails
import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.InvestmentStatus
import ir.sarmaye.manager.domain.util.PersianDate
import ir.sarmaye.manager.domain.util.formatCurrencyFa
import ir.sarmaye.manager.domain.util.formatProfitLabelFa
import ir.sarmaye.manager.domain.util.formatRemainingDaysFa
import ir.sarmaye.manager.ui.components.EmptyStateCard
import ir.sarmaye.manager.ui.components.StatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvestmentsScreen(
    onAddInvestment: () -> Unit,
    onEditInvestment: (Long) -> Unit,
    onOpenDecision: (Long) -> Unit,
    onEditDecision: (Long, Long) -> Unit,
    onOpenImageReport: (Long) -> Unit,
    onOpenCustomer: (Long) -> Unit,
    viewModel: InvestmentsViewModel = hiltViewModel()
) {
    val investments by viewModel.filteredInvestments.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "دوره‌های سرمایه‌گذاری",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddInvestment,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "افزودن دوره")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("بر اساس تاریخ") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("بر اساس مشتری") }
                )
            }

            // Filter rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filter.status == null,
                        onClick = { viewModel.setStatusFilter(null) },
                        label = { Text("همه وضعیت‌ها") }
                    )
                    InvestmentStatus.entries.forEach { st ->
                        FilterChip(
                            selected = filter.status == st,
                            onClick = { viewModel.setStatusFilter(if (filter.status == st) null else st) },
                            label = { Text(st.labelFa) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filter.currency == null,
                        onClick = { viewModel.setCurrencyFilter(null) },
                        label = { Text("همه ارزها") }
                    )
                    Currency.entries.forEach { cur ->
                        FilterChip(
                            selected = filter.currency == cur,
                            onClick = { viewModel.setCurrencyFilter(if (filter.currency == cur) null else cur) },
                            label = { Text(cur.labelFa) }
                        )
                    }
                    TimeRangeFilter.entries.forEach { range ->
                        if (range != TimeRangeFilter.ALL) {
                            FilterChip(
                                selected = filter.timeRange == range,
                                onClick = {
                                    viewModel.setTimeRangeFilter(
                                        if (filter.timeRange == range) TimeRangeFilter.ALL else range
                                    )
                                },
                                label = { Text(range.labelFa) }
                            )
                        }
                    }
                }
            }

            if (investments.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.DateRange,
                    title = "دوره‌ای یافت نشد",
                    subtitle = "فیلترها را تغییر دهید یا یک دوره سرمایه‌گذاری جدید ثبت کنید.",
                    modifier = Modifier.padding(16.dp)
                )
            } else if (selectedTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(investments, key = { it.investment.id }) { item ->
                        InvestmentListCard(
                            item = item,
                            onCustomerClick = { onOpenCustomer(item.customer.id) },
                            onEditInvestment = { onEditInvestment(item.investment.id) },
                            onOpenDecision = { onOpenDecision(item.investment.id) },
                            onEditDecision = { txId -> onEditDecision(item.investment.id, txId) },
                            onOpenImageReport = onOpenImageReport
                        )
                    }
                }
            } else {
                val grouped = investments.groupBy { it.customer }
                    .toList()
                    .sortedBy { it.first.name }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 88.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    grouped.forEach { (customer, itemsList) ->
                        item(key = "header_${customer.id}") {
                            Text(
                                text = customer.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { onOpenCustomer(customer.id) }
                                    .padding(vertical = 4.dp)
                            )
                        }
                        items(itemsList, key = { "grp_${it.investment.id}" }) { item ->
                            InvestmentListCard(
                                item = item,
                                onCustomerClick = { onOpenCustomer(customer.id) },
                                onEditInvestment = { onEditInvestment(item.investment.id) },
                                onOpenDecision = { onOpenDecision(item.investment.id) },
                                onEditDecision = { txId -> onEditDecision(item.investment.id, txId) },
                                onOpenImageReport = onOpenImageReport
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InvestmentListCard(
    item: InvestmentWithDetails,
    onCustomerClick: () -> Unit,
    onEditInvestment: () -> Unit,
    onOpenDecision: () -> Unit,
    onEditDecision: (Long) -> Unit,
    onOpenImageReport: (Long) -> Unit
) {
    val inv = item.investment
    val today = PersianDate.today()
    val endDate = PersianDate.fromEpochMillis(inv.endDate)
    val startDate = PersianDate.fromEpochMillis(inv.startDate)
    val days = today.daysUntil(endDate)
    val tx = item.transactions.firstOrNull()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.customer.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onCustomerClick)
                )
                StatusBadge(inv.status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatCurrencyFa(inv.principalAmount, inv.currency),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${inv.durationType.labelFa} • سود ${formatProfitLabelFa(inv.profitType, inv.profitValue, inv.currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "شروع: ${startDate.formatLong()}  |  سررسید: ${endDate.formatLong()}" +
                    if (inv.status == InvestmentStatus.ACTIVE) " (${formatRemainingDaysFa(days)})" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (inv.status == InvestmentStatus.ACTIVE) {
                    Button(
                        onClick = onOpenDecision,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("محاسبه و ثبت تصمیم")
                    }
                    OutlinedButton(
                        onClick = onEditInvestment,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("ویرایش")
                    }
                } else if (tx != null) {
                    OutlinedButton(
                        onClick = { onOpenImageReport(tx.id) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("گزارش تصویری")
                    }
                    OutlinedButton(
                        onClick = { onEditDecision(tx.id) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("ویرایش تصمیم")
                    }
                }
            }
        }
    }
}
