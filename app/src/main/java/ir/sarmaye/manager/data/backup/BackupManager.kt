package ir.sarmaye.manager.data.backup

import androidx.room.withTransaction
import ir.sarmaye.manager.data.datastore.AppSettings
import ir.sarmaye.manager.data.datastore.SettingsDataStore
import ir.sarmaye.manager.data.local.AppDatabase
import ir.sarmaye.manager.data.local.entity.CustomerEntity
import ir.sarmaye.manager.data.local.entity.InvestmentEntity
import ir.sarmaye.manager.data.local.entity.TransactionEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val customers: List<CustomerEntity>,
    val investments: List<InvestmentEntity>,
    val transactions: List<TransactionEntity>,
    val settings: AppSettings? = null
)

@Singleton
class BackupManager @Inject constructor(
    private val database: AppDatabase,
    private val settingsDataStore: SettingsDataStore
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToJson(): String {
        val customers = database.customerDao().getAllOnce()
        val investments = database.investmentDao().getAllOnce()
        val transactions = database.transactionDao().getAllOnce()
        val settings = settingsDataStore.getSettingsOnce().copy(pinHash = null) // do not expose hash in plain backup

        val payload = BackupPayload(
            customers = customers,
            investments = investments,
            transactions = transactions,
            settings = settings
        )
        return json.encodeToString(payload)
    }

    suspend fun restoreFromJson(rawJson: String) {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        database.withTransaction {
            database.transactionDao().deleteAll()
            database.investmentDao().deleteAll()
            database.customerDao().deleteAll()

            if (payload.customers.isNotEmpty()) {
                database.customerDao().insertAll(payload.customers)
            }
            if (payload.investments.isNotEmpty()) {
                database.investmentDao().insertAll(payload.investments)
            }
            if (payload.transactions.isNotEmpty()) {
                database.transactionDao().insertAll(payload.transactions)
            }
        }
        payload.settings?.let {
            settingsDataStore.restoreFromBackup(it, keepCurrentPinIfBackupEmpty = true)
        }
    }
}
