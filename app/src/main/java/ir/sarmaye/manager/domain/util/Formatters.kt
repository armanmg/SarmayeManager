package ir.sarmaye.manager.domain.util

import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.ProfitType
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

fun String.toPersianDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        sb.append(
            when (ch) {
                '0' -> '۰'
                '1' -> '۱'
                '2' -> '۲'
                '3' -> '۳'
                '4' -> '۴'
                '5' -> '۵'
                '6' -> '۶'
                '7' -> '۷'
                '8' -> '۸'
                '9' -> '۹'
                else -> ch
            }
        )
    }
    return sb.toString()
}

fun String.toEnglishDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        sb.append(
            when (ch) {
                '۰', '٠' -> '0'
                '۱', '١' -> '1'
                '۲', '٢' -> '2'
                '۳', '٣' -> '3'
                '۴', '٤' -> '4'
                '۵', '٥' -> '5'
                '۶', '٦' -> '6'
                '۷', '٧' -> '7'
                '۸', '٨' -> '8'
                '۹', '٩' -> '9'
                '٫' -> '.'
                else -> ch
            }
        )
    }
    return sb.toString()
}

fun formatNumberFa(value: Double): String {
    val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = '،'
        decimalSeparator = '.'
    }
    val hasFraction = abs(value - value.toLong()) > 0.005
    val pattern = if (hasFraction) "#,##0.##" else "#,##0"
    val formatted = DecimalFormat(pattern, symbols).format(value)
    return formatted.toPersianDigits()
}

fun formatCurrencyFa(amount: Double, currency: Currency): String {
    return "${formatNumberFa(amount)} ${currency.unitFa}"
}

fun formatProfitLabelFa(profitType: ProfitType, profitValue: Double, currency: Currency): String {
    return when (profitType) {
        ProfitType.PERCENTAGE -> "${formatNumberFa(profitValue)}٪"
        ProfitType.FIXED_AMOUNT -> formatCurrencyFa(profitValue, currency)
    }
}

fun formatRemainingDaysFa(days: Long): String {
    return when {
        days < 0 -> "${formatNumberFa(abs(days).toDouble())} روز گذشته"
        days == 0L -> "امروز"
        days == 1L -> "فردا"
        else -> "${formatNumberFa(days.toDouble())} روز مانده"
    }
}
