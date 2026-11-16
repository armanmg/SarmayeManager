package ir.sarmaye.manager.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import ir.sarmaye.manager.data.local.entity.CustomerEntity
import ir.sarmaye.manager.data.local.entity.CustomerWithInvestments
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Transaction
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    fun observeAllWithInvestments(): Flow<List<CustomerWithInvestments>>

    @Transaction
    @Query("SELECT * FROM customers WHERE id = :customerId")
    fun observeByIdWithInvestments(customerId: Long): Flow<CustomerWithInvestments?>

    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :customerId")
    suspend fun getById(customerId: Long): CustomerEntity?

    @Query("SELECT * FROM customers")
    suspend fun getAllOnce(): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(customers: List<CustomerEntity>)

    @Update
    suspend fun update(customer: CustomerEntity)

    @Delete
    suspend fun delete(customer: CustomerEntity)

    @Query("DELETE FROM customers")
    suspend fun deleteAll()
}
