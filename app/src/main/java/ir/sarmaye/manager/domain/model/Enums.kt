package ir.sarmaye.manager.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class DurationType(val months: Int, val labelFa: String) {
    ONE_MONTH(1, "۱ ماهه"),
    THREE_MONTH(3, "۳ ماهه"),
    SIX_MONTH(6, "۶ ماهه"),
    ONE_YEAR(12, "۱ ساله")
}

@Serializable
enum class Currency(val labelFa: String, val unitFa: String, val symbol: String) {
    USD("دلار", "دلار", "$"),
    USDT("تتر", "تتر", "USDT"),
    TOMAN("تومان", "تومان", "تومان")
}

@Serializable
enum class ProfitType(val labelFa: String) {
    PERCENTAGE("درصدی"),
    FIXED_AMOUNT("مبلغ ثابت")
}

@Serializable
enum class InvestmentStatus(val labelFa: String) {
    ACTIVE("فعال"),
    CLOSED("بسته"),
    RENEWED("تمدیدشده")
}

@Serializable
enum class TransactionType(val labelFa: String) {
    FULL_WITHDRAW("برداشت کامل"),
    PARTIAL_WITHDRAW("برداشت بخشی"),
    FULL_PROFIT_REINVEST("اضافه شدن کل سود"),
    PARTIAL_PROFIT_REINVEST("اضافه شدن بخشی از سود"),
    ADDITIONAL_DEPOSIT("واریز اضافه")
}

@Serializable
enum class ThemeMode(val labelFa: String) {
    LIGHT("روشن"),
    DARK("تیره"),
    SYSTEM("سیستم")
}
