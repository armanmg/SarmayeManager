package ir.sarmaye.manager.ui.screens.customers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.sarmaye.manager.data.local.entity.CustomerEntity
import ir.sarmaye.manager.data.local.entity.CustomerWithInvestments
import ir.sarmaye.manager.data.local.entity.InvestmentWithDetails
import ir.sarmaye.manager.data.repository.SarmayeRepository
import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.InvestmentStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomerListItemUi(
    val customer: CustomerEntity,
    val activeCount: Int,
    val activeTotals: Map<Currency, Double>
)

@HiltViewModel
class CustomersViewModel @Inject constructor(
    private val repository: SarmayeRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    val query: StateFlow<String> = searchQuery

    val customers: StateFlow<List<CustomerListItemUi>> = combine(
        repository.observeAllCustomersWithInvestments(),
        searchQuery
    ) { list, q ->
        val filtered = if (q.isBlank()) list else {
            val trimmed = q.trim()
            list.filter {
                it.customer.name.contains(trimmed, ignoreCase = true) ||
                    (it.customer.phone?.contains(trimmed, ignoreCase = true) == true)
            }
        }
        filtered.map { item ->
            val active = item.investments.filter { it.status == InvestmentStatus.ACTIVE }
            val totals = Currency.entries.associateWith { cur ->
                active.filter { it.currency == cur }.sumOf { it.principalAmount }
            }.filterValues { it > 0.0 }
            CustomerListItemUi(
                customer = item.customer,
                activeCount = active.size,
                activeTotals = totals
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun updateSearch(value: String) {
        searchQuery.value = value
    }

    fun observeCustomer(customerId: Long): Flow<CustomerWithInvestments?> =
        repository.observeCustomerWithInvestments(customerId)

    fun observeCustomerInvestments(customerId: Long): Flow<List<InvestmentWithDetails>> =
        repository.observeInvestmentsByCustomer(customerId)

    suspend fun getCustomer(customerId: Long): CustomerEntity? =
        repository.getCustomerById(customerId)

    fun saveCustomer(
        id: Long,
        name: String,
        phone: String?,
        note: String?,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val existing = if (id > 0L) repository.getCustomerById(id) else null
            val entity = CustomerEntity(
                id = id,
                name = name.trim(),
                phone = phone?.trim()?.takeIf { it.isNotEmpty() },
                note = note?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )
            val savedId = repository.saveCustomer(entity)
            onSaved(savedId)
        }
    }

    fun deleteCustomer(customer: CustomerEntity, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            onDeleted()
        }
    }
}
