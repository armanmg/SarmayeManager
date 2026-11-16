package ir.sarmaye.manager.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.sarmaye.manager.data.local.entity.InvestmentWithDetails
import ir.sarmaye.manager.data.repository.SarmayeRepository
import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.InvestmentStatus
import ir.sarmaye.manager.domain.util.PersianDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ReminderItemUi(
    val details: InvestmentWithDetails,
    val dueDatePersian: PersianDate,
    val remainingDays: Long
)

data class DashboardUiState(
    val activeCustomerCount: Int = 0,
    val activeTotalsByCurrency: Map<Currency, Double> = emptyMap(),
    val todayAndOverdue: List<ReminderItemUi> = emptyList(),
    val thisWeek: List<ReminderItemUi> = emptyList(),
    val thisMonth: List<ReminderItemUi> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    repository: SarmayeRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = repository.observeAllInvestmentsWithDetails()
        .map { all ->
            val today = PersianDate.today()
            val active = all.filter { it.investment.status == InvestmentStatus.ACTIVE }

            val activeCustomers = active.map { it.customer.id }.distinct().size
            val totals = Currency.entries.associateWith { cur ->
                active.filter { it.investment.currency == cur }
                    .sumOf { it.investment.principalAmount }
            }.filterValues { it > 0.0 }

            val reminderItems = active.map { item ->
                val due = PersianDate.fromEpochMillis(item.investment.endDate)
                ReminderItemUi(
                    details = item,
                    dueDatePersian = due,
                    remainingDays = today.daysUntil(due)
                )
            }.sortedBy { it.remainingDays }

            DashboardUiState(
                activeCustomerCount = activeCustomers,
                activeTotalsByCurrency = totals,
                todayAndOverdue = reminderItems.filter { it.remainingDays <= 0L },
                thisWeek = reminderItems.filter { it.remainingDays in 1L..7L },
                thisMonth = reminderItems.filter { it.remainingDays in 8L..30L },
                isLoading = false
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState()
        )
}
