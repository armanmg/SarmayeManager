package ir.sarmaye.manager.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class CustomerWithInvestments(
    @Embedded
    val customer: CustomerEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "customerId"
    )
    val investments: List<InvestmentEntity>
)

data class InvestmentWithDetails(
    @Embedded
    val investment: InvestmentEntity,
    @Relation(
        parentColumn = "customerId",
        entityColumn = "id"
    )
    val customer: CustomerEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "investmentId"
    )
    val transactions: List<TransactionEntity>
)
