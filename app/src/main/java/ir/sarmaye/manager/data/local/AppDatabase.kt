package ir.sarmaye.manager.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import ir.sarmaye.manager.data.local.dao.CustomerDao
import ir.sarmaye.manager.data.local.dao.InvestmentDao
import ir.sarmaye.manager.data.local.dao.TransactionDao
import ir.sarmaye.manager.data.local.entity.CustomerEntity
import ir.sarmaye.manager.data.local.entity.InvestmentEntity
import ir.sarmaye.manager.data.local.entity.TransactionEntity

@Database(
    entities = [
        CustomerEntity::class,
        InvestmentEntity::class,
        TransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun investmentDao(): InvestmentDao
    abstract fun transactionDao(): TransactionDao
}
