package ir.sarmaye.manager.domain.util

import ir.sarmaye.manager.domain.model.DurationType
import ir.sarmaye.manager.domain.model.ProfitType
import ir.sarmaye.manager.domain.model.TransactionType
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.round

data class DecisionResult(
    val newPrincipal: Double,
    val effectiveWithdrawAmount: Double,
    val effectiveAdditionalDeposit: Double,
    val shouldCloseAccount: Boolean
)

object InvestmentCalculator {

    fun calculateEndDate(
        startDateMillis: Long,
        durationType: DurationType,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val start = PersianDate.fromEpochMillis(startDateMillis, zoneId)
        return start.addMonths(durationType.months).toEpochMillis(zoneId)
    }

    fun calculateProfit(
        principal: Double,
        profitType: ProfitType,
        profitValue: Double
    ): Double {
        if (principal <= 0.0 || profitValue < 0.0) return 0.0
        val raw = when (profitType) {
            ProfitType.PERCENTAGE -> principal * (profitValue / 100.0)
            ProfitType.FIXED_AMOUNT -> profitValue
        }
        return roundMoney(raw)
    }

    fun calculateDecisionResult(
        principal: Double,
        calculatedProfit: Double,
        type: TransactionType,
        withdrawAmount: Double = 0.0,
        additionalDeposit: Double = 0.0
    ): DecisionResult {
        val safePrincipal = max(0.0, principal)
        val safeProfit = max(0.0, calculatedProfit)
        val safeWithdraw = max(0.0, withdrawAmount)
        val safeDeposit = max(0.0, additionalDeposit)

        return when (type) {
            TransactionType.FULL_WITHDRAW -> DecisionResult(
                newPrincipal = 0.0,
                effectiveWithdrawAmount = roundMoney(safePrincipal + safeProfit),
                effectiveAdditionalDeposit = 0.0,
                shouldCloseAccount = true
            )

            TransactionType.PARTIAL_WITHDRAW -> {
                val total = safePrincipal + safeProfit
                val clampedWithdraw = safeWithdraw.coerceAtMost(total)
                val remaining = roundMoney(max(0.0, total - clampedWithdraw))
                DecisionResult(
                    newPrincipal = remaining,
                    effectiveWithdrawAmount = roundMoney(clampedWithdraw),
                    effectiveAdditionalDeposit = 0.0,
                    shouldCloseAccount = remaining <= 0.0
                )
            }

            TransactionType.FULL_PROFIT_REINVEST -> DecisionResult(
                newPrincipal = roundMoney(safePrincipal + safeProfit),
                effectiveWithdrawAmount = 0.0,
                effectiveAdditionalDeposit = 0.0,
                shouldCloseAccount = false
            )

            TransactionType.PARTIAL_PROFIT_REINVEST -> {
                val clampedProfitWithdraw = safeWithdraw.coerceAtMost(safeProfit)
                val addedProfit = max(0.0, safeProfit - clampedProfitWithdraw)
                DecisionResult(
                    newPrincipal = roundMoney(safePrincipal + addedProfit),
                    effectiveWithdrawAmount = roundMoney(clampedProfitWithdraw),
                    effectiveAdditionalDeposit = 0.0,
                    shouldCloseAccount = false
                )
            }

            TransactionType.ADDITIONAL_DEPOSIT -> DecisionResult(
                newPrincipal = roundMoney(safePrincipal + safeProfit + safeDeposit),
                effectiveWithdrawAmount = 0.0,
                effectiveAdditionalDeposit = roundMoney(safeDeposit),
                shouldCloseAccount = false
            )
        }
    }

    fun roundMoney(value: Double): Double {
        return round(value * 100.0) / 100.0
    }
}
