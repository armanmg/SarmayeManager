package ir.sarmaye.manager.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.sarmaye.manager.domain.model.TransactionType
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = InvestmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["investmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["investmentId"]),
        Index(value = ["transactionDate"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val investmentId: Long,
    val transactionDate: Long,
    val type: TransactionType,
    val calculatedProfit: Double,
    val withdrawAmount: Double = 0.0,
    val additionalDeposit: Double = 0.0,
    val newPrincipal: Double,
    val description: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
