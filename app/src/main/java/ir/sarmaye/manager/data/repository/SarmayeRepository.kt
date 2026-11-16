package ir.sarmaye.manager.data.repository

import androidx.room.withTransaction
import ir.sarmaye.manager.data.local.AppDatabase
import ir.sarmaye.manager.data.local.entity.CustomerEntity
import ir.sarmaye.manager.data.local.entity.CustomerWithInvestments
import ir.sarmaye.manager.data.local.entity.InvestmentEntity
import ir.sarmaye.manager.data.local.entity.InvestmentWithDetails
import ir.sarmaye.manager.data.local.entity.TransactionEntity
import ir.sarmaye.manager.domain.model.DurationType
import ir.sarmaye.manager.domain.model.InvestmentStatus
import ir.sarmaye.manager.domain.model.ProfitType
import ir.sarmaye.manager.domain.model.TransactionType
import ir.sarmaye.manager.domain.util.InvestmentCalculator
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SarmayeRepository @Inject constructor(
    private val database: AppDatabase
) {
    private val customerDao = database.customerDao()
    private val investmentDao = database.investmentDao()
    private val transactionDao = database.transactionDao()

    fun observeAllCustomersWithInvestments(): Flow<List<CustomerWithInvestments>> =
        customerDao.observeAllWithInvestments()

    fun observeCustomerWithInvestments(customerId: Long): Flow<CustomerWithInvestments?> =
        customerDao.observeByIdWithInvestments(customerId)

    fun observeAllCustomers(): Flow<List<CustomerEntity>> =
        customerDao.observeAll()

    fun observeAllInvestmentsWithDetails(): Flow<List<InvestmentWithDetails>> =
        investmentDao.observeAllWithDetails()

    fun observeInvestmentsByCustomer(customerId: Long): Flow<List<InvestmentWithDetails>> =
        investmentDao.observeByCustomerWithDetails(customerId)

    fun observeInvestmentDetails(investmentId: Long): Flow<InvestmentWithDetails?> =
        investmentDao.observeByIdWithDetails(investmentId)

    fun observeAllTransactions(): Flow<List<TransactionEntity>> =
        transactionDao.observeAll()

    suspend fun getCustomerById(customerId: Long): CustomerEntity? =
        customerDao.getById(customerId)

    suspend fun getInvestmentWithDetails(investmentId: Long): InvestmentWithDetails? =
        investmentDao.getByIdWithDetails(investmentId)

    suspend fun getTransactionById(transactionId: Long): TransactionEntity? =
        transactionDao.getById(transactionId)

    suspend fun getChildInvestment(parentInvestmentId: Long): InvestmentEntity? =
        investmentDao.getChildInvestment(parentInvestmentId)

    suspend fun getActiveInvestmentsOnce(): List<InvestmentWithDetails> =
        investmentDao.getByStatusWithDetailsOnce(InvestmentStatus.ACTIVE)

    suspend fun saveCustomer(customer: CustomerEntity): Long {
        return if (customer.id == 0L) {
            customerDao.insert(customer)
        } else {
            customerDao.update(customer)
            customer.id
        }
    }

    suspend fun deleteCustomer(customer: CustomerEntity) {
        customerDao.delete(customer)
    }

    suspend fun saveInvestment(investment: InvestmentEntity): Long {
        val now = System.currentTimeMillis()
        return if (investment.id == 0L) {
            investmentDao.insert(investment.copy(createdAt = now, updatedAt = now))
        } else {
            investmentDao.update(investment.copy(updatedAt = now))
            investment.id
        }
    }

    suspend fun deleteInvestment(investment: InvestmentEntity) {
        investmentDao.delete(investment)
    }

    suspend fun recordDecision(
        investmentId: Long,
        decisionType: TransactionType,
        calculatedProfit: Double,
        withdrawAmount: Double,
        additionalDeposit: Double,
        description: String?,
        newDurationType: DurationType,
        newProfitType: ProfitType,
        newProfitValue: Double
    ): Long {
        return database.withTransaction {
            val investment = investmentDao.getById(investmentId)
                ?: throw IllegalStateException("دوره سرمایه‌گذاری یافت نشد")

            val result = InvestmentCalculator.calculateDecisionResult(
                principal = investment.principalAmount,
                calculatedProfit = calculatedProfit,
                type = decisionType,
                withdrawAmount = withdrawAmount,
                additionalDeposit = additionalDeposit
            )

            val now = System.currentTimeMillis()
            val updatedStatus = if (result.shouldCloseAccount) {
                InvestmentStatus.CLOSED
            } else {
                InvestmentStatus.RENEWED
            }

            investmentDao.update(
                investment.copy(
                    status = updatedStatus,
                    updatedAt = now
                )
            )

            val txId = transactionDao.insert(
                TransactionEntity(
                    investmentId = investment.id,
                    transactionDate = investment.endDate,
                    type = decisionType,
                    calculatedProfit = InvestmentCalculator.roundMoney(calculatedProfit),
                    withdrawAmount = result.effectiveWithdrawAmount,
                    additionalDeposit = result.effectiveAdditionalDeposit,
                    newPrincipal = result.newPrincipal,
                    description = description?.takeIf { it.isNotBlank() },
                    createdAt = now
                )
            )

            if (!result.shouldCloseAccount && result.newPrincipal > 0.0) {
                val nextStart = investment.endDate
                val nextEnd = InvestmentCalculator.calculateEndDate(nextStart, newDurationType)
                investmentDao.insert(
                    InvestmentEntity(
                        customerId = investment.customerId,
                        startDate = nextStart,
                        endDate = nextEnd,
                        durationType = newDurationType,
                        principalAmount = result.newPrincipal,
                        currency = investment.currency,
                        profitType = newProfitType,
                        profitValue = newProfitValue,
                        status = InvestmentStatus.ACTIVE,
                        parentInvestmentId = investment.id,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }

            txId
        }
    }

    suspend fun updateDecision(
        transactionId: Long,
        decisionType: TransactionType,
        calculatedProfit: Double,
        withdrawAmount: Double,
        additionalDeposit: Double,
        description: String?,
        newDurationType: DurationType,
        newProfitType: ProfitType,
        newProfitValue: Double
    ): Long {
        return database.withTransaction {
            val existingTx = transactionDao.getById(transactionId)
                ?: throw IllegalStateException("تراکنش یافت نشد")
            val investment = investmentDao.getById(existingTx.investmentId)
                ?: throw IllegalStateException("دوره سرمایه‌گذاری یافت نشد")

            val result = InvestmentCalculator.calculateDecisionResult(
                principal = investment.principalAmount,
                calculatedProfit = calculatedProfit,
                type = decisionType,
                withdrawAmount = withdrawAmount,
                additionalDeposit = additionalDeposit
            )

            val now = System.currentTimeMillis()
            val updatedStatus = if (result.shouldCloseAccount) {
                InvestmentStatus.CLOSED
            } else {
                InvestmentStatus.RENEWED
            }

            investmentDao.update(
                investment.copy(
                    status = updatedStatus,
                    updatedAt = now
                )
            )

            transactionDao.update(
                existingTx.copy(
                    type = decisionType,
                    calculatedProfit = InvestmentCalculator.roundMoney(calculatedProfit),
                    withdrawAmount = result.effectiveWithdrawAmount,
                    additionalDeposit = result.effectiveAdditionalDeposit,
                    newPrincipal = result.newPrincipal,
                    description = description?.takeIf { it.isNotBlank() }
                )
            )

            val child = investmentDao.getChildInvestment(investment.id)
            if (result.shouldCloseAccount || result.newPrincipal <= 0.0) {
                if (child != null && transactionDao.getByInvestmentOnce(child.id).isEmpty()) {
                    investmentDao.delete(child)
                }
            } else {
                if (child != null) {
                    val nextEnd = InvestmentCalculator.calculateEndDate(child.startDate, newDurationType)
                    investmentDao.update(
                        child.copy(
                            durationType = newDurationType,
                            endDate = nextEnd,
                            principalAmount = result.newPrincipal,
                            profitType = newProfitType,
                            profitValue = newProfitValue,
                            updatedAt = now
                        )
                    )
                } else {
                    val nextStart = investment.endDate
                    val nextEnd = InvestmentCalculator.calculateEndDate(nextStart, newDurationType)
                    investmentDao.insert(
                        InvestmentEntity(
                            customerId = investment.customerId,
                            startDate = nextStart,
                            endDate = nextEnd,
                            durationType = newDurationType,
                            principalAmount = result.newPrincipal,
                            currency = investment.currency,
                            profitType = newProfitType,
                            profitValue = newProfitValue,
                            status = InvestmentStatus.ACTIVE,
                            parentInvestmentId = investment.id,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
            }

            existingTx.id
        }
    }
}
