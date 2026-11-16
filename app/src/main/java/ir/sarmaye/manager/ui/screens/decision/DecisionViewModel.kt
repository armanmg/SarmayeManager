package ir.sarmaye.manager.ui.screens.decision

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.sarmaye.manager.data.local.entity.InvestmentWithDetails
import ir.sarmaye.manager.data.local.entity.TransactionEntity
import ir.sarmaye.manager.data.repository.SarmayeRepository
import ir.sarmaye.manager.domain.model.DurationType
import ir.sarmaye.manager.domain.model.ProfitType
import ir.sarmaye.manager.domain.model.TransactionType
import ir.sarmaye.manager.notifications.NotificationScheduler
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DecisionLoadData(
    val details: InvestmentWithDetails,
    val existingTransaction: TransactionEntity?,
    val nextDuration: DurationType,
    val nextProfitType: ProfitType,
    val nextProfitValue: Double
)

@HiltViewModel
class DecisionViewModel @Inject constructor(
    private val repository: SarmayeRepository,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    suspend fun loadData(investmentId: Long, editTransactionId: Long): DecisionLoadData? {
        val details = repository.getInvestmentWithDetails(investmentId) ?: return null
        val existingTx = if (editTransactionId > 0L) {
            repository.getTransactionById(editTransactionId)
        } else {
            details.transactions.firstOrNull()
        }
        val childInv = repository.getChildInvestment(investmentId)
        return DecisionLoadData(
            details = details,
            existingTransaction = existingTx,
            nextDuration = childInv?.durationType ?: details.investment.durationType,
            nextProfitType = childInv?.profitType ?: details.investment.profitType,
            nextProfitValue = childInv?.profitValue ?: details.investment.profitValue
        )
    }

    fun submitDecision(
        investmentId: Long,
        editTransactionId: Long,
        decisionType: TransactionType,
        calculatedProfit: Double,
        withdrawAmount: Double,
        additionalDeposit: Double,
        description: String?,
        newDurationType: DurationType,
        newProfitType: ProfitType,
        newProfitValue: Double,
        onCompleted: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val txId = if (editTransactionId > 0L) {
                repository.updateDecision(
                    transactionId = editTransactionId,
                    decisionType = decisionType,
                    calculatedProfit = calculatedProfit,
                    withdrawAmount = withdrawAmount,
                    additionalDeposit = additionalDeposit,
                    description = description,
                    newDurationType = newDurationType,
                    newProfitType = newProfitType,
                    newProfitValue = newProfitValue
                )
            } else {
                repository.recordDecision(
                    investmentId = investmentId,
                    decisionType = decisionType,
                    calculatedProfit = calculatedProfit,
                    withdrawAmount = withdrawAmount,
                    additionalDeposit = additionalDeposit,
                    description = description,
                    newDurationType = newDurationType,
                    newProfitType = newProfitType,
                    newProfitValue = newProfitValue
                )
            }
            notificationScheduler.rescheduleAll()
            onCompleted(txId)
        }
    }
}
