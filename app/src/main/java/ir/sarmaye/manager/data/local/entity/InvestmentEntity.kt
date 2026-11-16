package ir.sarmaye.manager.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.DurationType
import ir.sarmaye.manager.domain.model.InvestmentStatus
import ir.sarmaye.manager.domain.model.ProfitType
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "investments",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["customerId"]),
        Index(value = ["endDate"]),
        Index(value = ["status"])
    ]
)
data class InvestmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val customerId: Long,
    val startDate: Long,
    val endDate: Long,
    val durationType: DurationType,
    val principalAmount: Double,
    val currency: Currency,
    val profitType: ProfitType,
    val profitValue: Double,
    val status: InvestmentStatus = InvestmentStatus.ACTIVE,
    val parentInvestmentId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
