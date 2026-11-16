package ir.sarmaye.manager.domain

import ir.sarmaye.manager.domain.model.DurationType
import ir.sarmaye.manager.domain.model.ProfitType
import ir.sarmaye.manager.domain.model.TransactionType
import ir.sarmaye.manager.domain.util.InvestmentCalculator
import ir.sarmaye.manager.domain.util.PersianDate
import ir.sarmaye.manager.domain.util.PinHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class InvestmentCalculatorTest {

    @Test
    fun calculateEndDate_matchesThreeMonthsJalali() {
        val zone = ZoneId.of("Asia/Tehran")
        val startMillis = PersianDate(1405, 5, 12).toEpochMillis(zone)
        val endMillis = InvestmentCalculator.calculateEndDate(startMillis, DurationType.THREE_MONTH, zone)
        assertEquals(PersianDate(1405, 8, 12), PersianDate.fromEpochMillis(endMillis, zone))
    }

    @Test
    fun calculateProfit_percentageAndFixed() {
        val pctProfit = InvestmentCalculator.calculateProfit(1000.0, ProfitType.PERCENTAGE, 12.0)
        assertEquals(120.0, pctProfit, 0.001)

        val fixedProfit = InvestmentCalculator.calculateProfit(1000.0, ProfitType.FIXED_AMOUNT, 85.5)
        assertEquals(85.5, fixedProfit, 0.001)
    }

    @Test
    fun calculateDecisionResult_allFiveDecisionTypes() {
        val principal = 1000.0
        val profit = 120.0

        // 1. FULL_WITHDRAW
        val fullWithdraw = InvestmentCalculator.calculateDecisionResult(
            principal, profit, TransactionType.FULL_WITHDRAW
        )
        assertEquals(0.0, fullWithdraw.newPrincipal, 0.001)
        assertEquals(1120.0, fullWithdraw.effectiveWithdrawAmount, 0.001)
        assertTrue(fullWithdraw.shouldCloseAccount)

        // 2. PARTIAL_WITHDRAW
        val partialWithdraw = InvestmentCalculator.calculateDecisionResult(
            principal, profit, TransactionType.PARTIAL_WITHDRAW, withdrawAmount = 320.0
        )
        assertEquals(800.0, partialWithdraw.newPrincipal, 0.001)
        assertEquals(320.0, partialWithdraw.effectiveWithdrawAmount, 0.001)
        assertFalse(partialWithdraw.shouldCloseAccount)

        // 3. FULL_PROFIT_REINVEST
        val fullReinvest = InvestmentCalculator.calculateDecisionResult(
            principal, profit, TransactionType.FULL_PROFIT_REINVEST
        )
        assertEquals(1120.0, fullReinvest.newPrincipal, 0.001)
        assertFalse(fullReinvest.shouldCloseAccount)

        // 4. PARTIAL_PROFIT_REINVEST (withdraw 50 from 120 profit -> +70 added)
        val partialReinvest = InvestmentCalculator.calculateDecisionResult(
            principal, profit, TransactionType.PARTIAL_PROFIT_REINVEST, withdrawAmount = 50.0
        )
        assertEquals(1070.0, partialReinvest.newPrincipal, 0.001)
        assertEquals(50.0, partialReinvest.effectiveWithdrawAmount, 0.001)
        assertFalse(partialReinvest.shouldCloseAccount)

        // 5. ADDITIONAL_DEPOSIT (1000 + 120 + 500)
        val addDeposit = InvestmentCalculator.calculateDecisionResult(
            principal, profit, TransactionType.ADDITIONAL_DEPOSIT, additionalDeposit = 500.0
        )
        assertEquals(1620.0, addDeposit.newPrincipal, 0.001)
        assertEquals(500.0, addDeposit.effectiveAdditionalDeposit, 0.001)
        assertFalse(addDeposit.shouldCloseAccount)
    }

    @Test
    fun pinHasher_hashesAndVerifiesSafely() {
        val hash1 = PinHasher.hashPin("13579")
        val hash2 = PinHasher.hashPin("13579")
        assertTrue(hash1 != hash2) // unique salts
        assertTrue(PinHasher.verifyPin("13579", hash1))
        assertTrue(PinHasher.verifyPin("13579", hash2))
        assertFalse(PinHasher.verifyPin("13570", hash1))
        assertFalse(PinHasher.verifyPin("13579", "corrupted"))
    }
}
