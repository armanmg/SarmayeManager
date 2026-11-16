package ir.sarmaye.manager.ui.screens.investments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.sarmaye.manager.data.datastore.SettingsDataStore
import ir.sarmaye.manager.data.local.entity.CustomerEntity
import ir.sarmaye.manager.data.local.entity.InvestmentEntity
import ir.sarmaye.manager.data.local.entity.InvestmentWithDetails
import ir.sarmaye.manager.data.repository.SarmayeRepository
import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.DurationType
import ir.sarmaye.manager.domain.model.InvestmentStatus
import ir.sarmaye.manager.domain.model.ProfitType
import ir.sarmaye.manager.domain.util.InvestmentCalculator
import ir.sarmaye.manager.domain.util.PersianDate
import ir.sarmaye.manager.notifications.NotificationScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class TimeRangeFilter(val labelFa: String) {
    ALL("همه زمان‌ها"),
    TODAY("امروز"),
    NEXT_7_DAYS("۷ روز آینده"),
    NEXT_30_DAYS("۳۰ روز آینده"),
    OVERDUE("سررسید گذشته")
}

data class InvestmentsFilterState(
    val status: InvestmentStatus? = null,
    val currency: Currency? = null,
    val timeRange: TimeRangeFilter = TimeRangeFilter.ALL
)

@HiltViewModel
class InvestmentsViewModel @Inject constructor(
    private val repository: SarmayeRepository,
    private val settingsDataStore: SettingsDataStore,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val _filter = MutableStateFlow(InvestmentsFilterState())
    val filter: StateFlow<InvestmentsFilterState> = _filter

    val allCustomers: StateFlow<List<CustomerEntity>> = repository.observeAllCustomers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredInvestments: StateFlow<List<InvestmentWithDetails>> = combine(
        repository.observeAllInvestmentsWithDetails(),
        _filter
    ) { list, f ->
        val today = PersianDate.today()
        list.filter { item ->
            val statusOk = f.status == null || item.investment.status == f.status
            val currencyOk = f.currency == null || item.investment.currency == f.currency
            val days = today.daysUntil(PersianDate.fromEpochMillis(item.investment.endDate))
            val timeOk = when (f.timeRange) {
                TimeRangeFilter.ALL -> true
                TimeRangeFilter.TODAY -> days == 0L
                TimeRangeFilter.NEXT_7_DAYS -> days in 0L..7L
                TimeRangeFilter.NEXT_30_DAYS -> days in 0L..30L
                TimeRangeFilter.OVERDUE -> days < 0L
            }
            statusOk && currencyOk && timeOk
        }.sortedBy { it.investment.endDate }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setStatusFilter(status: InvestmentStatus?) {
        _filter.value = _filter.value.copy(status = status)
    }

    fun setCurrencyFilter(currency: Currency?) {
        _filter.value = _filter.value.copy(currency = currency)
    }

    fun setTimeRangeFilter(range: TimeRangeFilter) {
        _filter.value = _filter.value.copy(timeRange = range)
    }

    suspend fun getDefaultCurrency(): Currency {
        return settingsDataStore.getSettingsOnce().defaultCurrency
    }

    suspend fun getInvestmentDetails(investmentId: Long): InvestmentWithDetails? {
        return repository.getInvestmentWithDetails(investmentId)
    }

    fun quickCreateCustomer(name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repository.saveCustomer(CustomerEntity(name = name.trim()))
            onCreated(id)
        }
    }

    fun saveInvestment(
        investmentId: Long,
        customerId: Long,
        startDateMillis: Long,
        durationType: DurationType,
        principalAmount: Double,
        currency: Currency,
        profitType: ProfitType,
        profitValue: Double,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val existing = if (investmentId > 0L) repository.getInvestmentWithDetails(investmentId)?.investment else null
            val endDateMillis = InvestmentCalculator.calculateEndDate(startDateMillis, durationType)
            val entity = InvestmentEntity(
                id = investmentId,
                customerId = customerId,
                startDate = startDateMillis,
                endDate = endDateMillis,
                durationType = durationType,
                principalAmount = principalAmount,
                currency = currency,
                profitType = profitType,
                profitValue = profitValue,
                status = existing?.status ?: InvestmentStatus.ACTIVE,
                parentInvestmentId = existing?.parentInvestmentId,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            repository.saveInvestment(entity)
            notificationScheduler.rescheduleAll()
            onSaved()
        }
    }

    fun deleteInvestment(investment: InvestmentEntity) {
        viewModelScope.launch {
            repository.deleteInvestment(investment)
            notificationScheduler.rescheduleAll()
        }
    }
}
