package ir.sarmaye.manager.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import ir.sarmaye.manager.data.local.entity.InvestmentEntity
import ir.sarmaye.manager.data.local.entity.InvestmentWithDetails
import ir.sarmaye.manager.domain.model.InvestmentStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface InvestmentDao {
    @Transaction
    @Query("SELECT * FROM investments ORDER BY endDate ASC")
    fun observeAllWithDetails(): Flow<List<InvestmentWithDetails>>

    @Transaction
    @Query("SELECT * FROM investments WHERE status = :status ORDER BY endDate ASC")
    fun observeByStatusWithDetails(status: InvestmentStatus): Flow<List<InvestmentWithDetails>>

    @Transaction
    @Query("SELECT * FROM investments WHERE customerId = :customerId ORDER BY startDate DESC, id DESC")
    fun observeByCustomerWithDetails(customerId: Long): Flow<List<InvestmentWithDetails>>

    @Transaction
    @Query("SELECT * FROM investments WHERE id = :investmentId")
    fun observeByIdWithDetails(investmentId: Long): Flow<InvestmentWithDetails?>

    @Transaction
    @Query("SELECT * FROM investments WHERE id = :investmentId")
    suspend fun getByIdWithDetails(investmentId: Long): InvestmentWithDetails?

    @Transaction
    @Query("SELECT * FROM investments WHERE status = :status ORDER BY endDate ASC")
    suspend fun getByStatusWithDetailsOnce(status: InvestmentStatus = InvestmentStatus.ACTIVE): List<InvestmentWithDetails>

    @Query("SELECT * FROM investments WHERE id = :investmentId")
    suspend fun getById(investmentId: Long): InvestmentEntity?

    @Query("SELECT * FROM investments WHERE parentInvestmentId = :parentId LIMIT 1")
    suspend fun getChildInvestment(parentId: Long): InvestmentEntity?

    @Query("SELECT * FROM investments")
    suspend fun getAllOnce(): List<InvestmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(investment: InvestmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(investments: List<InvestmentEntity>)

    @Update
    suspend fun update(investment: InvestmentEntity)

    @Delete
    suspend fun delete(investment: InvestmentEntity)

    @Query("DELETE FROM investments")
    suspend fun deleteAll()
}
