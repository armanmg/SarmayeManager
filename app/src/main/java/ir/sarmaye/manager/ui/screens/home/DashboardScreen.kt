package ir.sarmaye.manager.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.sarmaye.manager.domain.util.PersianDate
import ir.sarmaye.manager.domain.util.formatCurrencyFa
import ir.sarmaye.manager.domain.util.formatNumberFa
import ir.sarmaye.manager.domain.util.formatRemainingDaysFa
import ir.sarmaye.manager.ui.components.EmptyStateCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onAddInvestment: () -> Unit,
    onOpenDecision: (Long) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val todayText = PersianDate.today().formatLong()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "مدیریت سرمایه",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "امروز $todayText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddInvestment,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "افزودن سرمایه")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Summary Card
            item {
                DashboardSummaryCard(state)
            }

            if (state.todayAndOverdue.isEmpty() && state.thisWeek.isEmpty() && state.thisMonth.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.NotificationsActive,
                        title = "پرداخت نزدیک یا سررسید شده‌ای وجود ندارد",
                        subtitle = "سرمایه‌گذاری‌های جدید را با دکمه + ثبت کنید تا یادآورها اینجا نمایش داده شوند."
                    )
                }
            } else {
                if (state.todayAndOverdue.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "امروز و سررسید گذشته",
                            count = state.todayAndOverdue.size,
                            highlightColor = MaterialTheme.colorScheme.error
                        )
                    }
                    items(state.todayAndOverdue, key = { "today_${it.details.investment.id}" }) { item ->
                        ReminderCard(item = item, onOpenDecision = onOpenDecision)
                    }
                }

                if (state.thisWeek.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "این هفته (۷ روز آینده)",
                            count = state.thisWeek.size,
                            highlightColor = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    items(state.thisWeek, key = { "week_${it.details.investment.id}" }) { item ->
                        ReminderCard(item = item, onOpenDecision = onOpenDecision)
                    }
                }

                if (state.thisMonth.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "این ماه (۳۰ روز آینده)",
                            count = state.thisMonth.size,
                            highlightColor = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(state.thisMonth, key = { "month_${it.details.investment.id}" }) { item ->
                        ReminderCard(item = item, onOpenDecision = onOpenDecision)
                    }
                }
            }

            item { Spacer(Modifier.height(64.dp)) }
        }
    }
}

@Composable
private fun DashboardSummaryCard(state: DashboardUiState) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0F766E),
            Color(0xFF0D9488)
        )
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(gradient)
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "خلاصه سرمایه فعال",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${formatNumberFa(state.activeCustomerCount.toDouble())} مشتری فعال",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))

            if (state.activeTotalsByCurrency.isEmpty()) {
                Text(
                    text = "هنوز سرمایه فعالی ثبت نشده است",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.activeTotalsByCurrency.forEach { (currency, total) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "مجموع ${currency.labelFa}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = formatCurrencyFa(total, currency),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    highlightColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(highlightColor.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = "${formatNumberFa(count.toDouble())} مورد",
                style = MaterialTheme.typography.labelMedium,
                color = highlightColor
            )
        }
    }
}

@Composable
private fun ReminderCard(
    item: ReminderItemUi,
    onOpenDecision: (Long) -> Unit
) {
    val inv = item.details.investment
    val isUrgent = item.remainingDays <= 0L
    val badgeColor = when {
        item.remainingDays < 0L -> MaterialTheme.colorScheme.error
        item.remainingDays == 0L -> MaterialTheme.colorScheme.error
        item.remainingDays <= 7L -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.details.customer.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = formatRemainingDaysFa(item.remainingDays),
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "مبلغ اصل: ${formatCurrencyFa(inv.principalAmount, inv.currency)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.height(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = item.dueDatePersian.formatLong(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = { onOpenDecision(inv.id) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isUrgent) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (isUrgent) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Text("محاسبه و ثبت تصمیم")
            }
        }
    }
}
