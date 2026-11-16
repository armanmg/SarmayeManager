package ir.sarmaye.manager.data.local

import androidx.room.TypeConverter
import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.DurationType
import ir.sarmaye.manager.domain.model.InvestmentStatus
import ir.sarmaye.manager.domain.model.ProfitType
import ir.sarmaye.manager.domain.model.TransactionType

class Converters {
    @TypeConverter
    fun fromDurationType(value: DurationType): String = value.name

    @TypeConverter
    fun toDurationType(value: String): DurationType = DurationType.valueOf(value)

    @TypeConverter
    fun fromCurrency(value: Currency): String = value.name

    @TypeConverter
    fun toCurrency(value: String): Currency = Currency.valueOf(value)

    @TypeConverter
    fun fromProfitType(value: ProfitType): String = value.name

    @TypeConverter
    fun toProfitType(value: String): ProfitType = ProfitType.valueOf(value)

    @TypeConverter
    fun fromInvestmentStatus(value: InvestmentStatus): String = value.name

    @TypeConverter
    fun toInvestmentStatus(value: String): InvestmentStatus = InvestmentStatus.valueOf(value)

    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)
}
