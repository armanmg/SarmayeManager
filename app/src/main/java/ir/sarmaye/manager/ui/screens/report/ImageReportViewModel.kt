package ir.sarmaye.manager.ui.screens.report

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.sarmaye.manager.data.repository.SarmayeRepository
import ir.sarmaye.manager.reports.ImageReportData
import javax.inject.Inject

@HiltViewModel
class ImageReportViewModel @Inject constructor(
    private val repository: SarmayeRepository
) : ViewModel() {

    suspend fun loadReportData(transactionId: Long): ImageReportData? {
        val tx = repository.getTransactionById(transactionId) ?: return null
        val details = repository.getInvestmentWithDetails(tx.investmentId) ?: return null
        val nextInv = repository.getChildInvestment(tx.investmentId)
        return ImageReportData(
            customer = details.customer,
            investment = details.investment,
            transaction = tx,
            nextInvestment = nextInv
        )
    }
}
