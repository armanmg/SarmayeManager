package ir.sarmaye.manager.ui.screens.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.sarmaye.manager.data.local.entity.CustomerEntity
import ir.sarmaye.manager.data.repository.SarmayeRepository
import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.InvestmentStatus
import ir.sarmaye.manager.domain.util.PersianDate
import ir.sarmaye.manager.domain.util.toPersianDigits
import ir.sarmaye.manager.ui.components.ChartPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class TopCustomerUi(
    val customer: CustomerEntity,
    val activePrincipal: Double,
    val totalProfitPaid: Double,
    val currency: Currency
)

data class ReportsUiState(
    val selectedCurrency: Currency = Currency.USDT,
    val activeTotalsByCurrency: Map<Currency, Double> = emptyMap(),
    val totalPaidProfitsByCurrency: Map<Currency, Double> = emptyMap(),
    val chartPoints: List<ChartPoint> = emptyList(),
    val topCustomers: List<TopCustomerUi> = emptyList()
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    repository: SarmayeRepository
) : ViewModel() {

    private val selectedCurrency = MutableStateFlow(Currency.USDT)

    val uiState: StateFlow<ReportsUiState> = combine(
        repository.observeAllInvestmentsWithDetails(),
        selectedCurrency
    ) { all, cur ->
        val activeTotals = Currency.entries.associateWith { c ->
            all.filter { it.investment.status == InvestmentStatus.ACTIVE && it.investment.currency == c }
                .sumOf { it.investment.principalAmount }
        }.filterValues { it > 0.0 }

        val profitTotals = Currency.entries.associateWith { c ->
            all.filter { it.investment.currency == c }
                .flatMap { it.transactions }
                .sumOf { it.calculatedProfit }
        }.filterValues { it > 0.0 }

        // Build chronological chart points for selectedCurrency
        val curInvestments = all.filter { it.investment.currency == cur }
            .sortedBy { it.investment.startDate }

        val pointsByMonth = linkedMapOf<String, Double>()
        curInvestments.forEach { item ->
            val d = PersianDate.fromEpochMillis(item.investment.startDate)
            val key = "${d.monthNameFa} ${(d.year % 100).toString().toPersianDigits()}"
            // Sum active or started principal in that month snapshot
            val activeAtDate = curInvestments
                .filter {
                    it.investment.startDate <= item.investment.startDate &&
                        (it.investment.status == InvestmentStatus.ACTIVE || it.investment.endDate >= item.investment.startDate)
                }
                .sumOf { it.investment.principalAmount }
            pointsByMonth[key] = activeAtDate
        }
        val chartPoints = pointsByMonth.entries.map { ChartPoint(it.key, it.value) }

        // Top customers for selectedCurrency
        val topCustomers = curInvestments
            .groupBy { it.customer }
            .map { (customer, list) ->
                val activePrin = list.filter { it.investment.status == InvestmentStatus.ACTIVE }
                    .sumOf { it.investment.principalAmount }
                val totalProfit = list.flatMap { it.transactions }.sumOf { it.calculatedProfit }
                TopCustomerUi(
                    customer = customer,
                    activePrincipal = activePrin,
                    totalProfitPaid = totalProfit,
                    currency = cur
                )
            }
            .sortedByDescending { it.activePrincipal + it.totalProfitPaid }
            .take(10)

        ReportsUiState(
            selectedCurrency = cur,
            activeTotalsByCurrency = activeTotals,
            totalPaidProfitsByCurrency = profitTotals,
            chartPoints = chartPoints,
            topCustomers = topCustomers
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportsUiState()
    )

    fun selectCurrency(currency: Currency) {
        selectedCurrency.value = currency
    }
}
