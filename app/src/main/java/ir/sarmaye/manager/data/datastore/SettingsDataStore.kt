package ir.sarmaye.manager.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.ThemeMode
import ir.sarmaye.manager.domain.util.PinHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sarmaye_settings")

@Serializable
data class AppSettings(
    val pinHash: String? = null,
    val notificationTime1: String = "08:00",
    val notificationTime2: String = "13:00",
    val notificationTime3: String = "20:00",
    val reminderDaysBefore: Int = 1,
    val defaultCurrency: Currency = Currency.USDT,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoLockEnabled: Boolean = true
)

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val NOTIF_TIME_1 = stringPreferencesKey("notif_time_1")
        val NOTIF_TIME_2 = stringPreferencesKey("notif_time_2")
        val NOTIF_TIME_3 = stringPreferencesKey("notif_time_3")
        val REMINDER_DAYS_BEFORE = intPreferencesKey("reminder_days_before")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_LOCK_ENABLED = booleanPreferencesKey("auto_lock_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            pinHash = prefs[Keys.PIN_HASH],
            notificationTime1 = prefs[Keys.NOTIF_TIME_1] ?: "08:00",
            notificationTime2 = prefs[Keys.NOTIF_TIME_2] ?: "13:00",
            notificationTime3 = prefs[Keys.NOTIF_TIME_3] ?: "20:00",
            reminderDaysBefore = prefs[Keys.REMINDER_DAYS_BEFORE] ?: 1,
            defaultCurrency = prefs[Keys.DEFAULT_CURRENCY]
                ?.let { runCatching { Currency.valueOf(it) }.getOrNull() }
                ?: Currency.USDT,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            autoLockEnabled = prefs[Keys.AUTO_LOCK_ENABLED] ?: true
        )
    }

    suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()

    suspend fun setPin(pin: String) {
        val hashed = PinHasher.hashPin(pin)
        context.dataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hashed
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val currentHash = getSettingsOnce().pinHash ?: return false
        return PinHasher.verifyPin(pin, currentHash)
    }

    suspend fun updateNotificationTimes(time1: String, time2: String, time3: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIF_TIME_1] = time1
            prefs[Keys.NOTIF_TIME_2] = time2
            prefs[Keys.NOTIF_TIME_3] = time3
        }
    }

    suspend fun updateReminderDaysBefore(days: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REMINDER_DAYS_BEFORE] = days.coerceIn(0, 30)
        }
    }

    suspend fun updateDefaultCurrency(currency: Currency) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_CURRENCY] = currency.name
        }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun updateAutoLockEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_LOCK_ENABLED] = enabled
        }
    }

    suspend fun restoreFromBackup(settings: AppSettings, keepCurrentPinIfBackupEmpty: Boolean = true) {
        val existingPin = getSettingsOnce().pinHash
        context.dataStore.edit { prefs ->
            val pinToSave = settings.pinHash ?: if (keepCurrentPinIfBackupEmpty) existingPin else null
            if (pinToSave != null) {
                prefs[Keys.PIN_HASH] = pinToSave
            }
            prefs[Keys.NOTIF_TIME_1] = settings.notificationTime1
            prefs[Keys.NOTIF_TIME_2] = settings.notificationTime2
            prefs[Keys.NOTIF_TIME_3] = settings.notificationTime3
            prefs[Keys.REMINDER_DAYS_BEFORE] = settings.reminderDaysBefore
            prefs[Keys.DEFAULT_CURRENCY] = settings.defaultCurrency.name
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.AUTO_LOCK_ENABLED] = settings.autoLockEnabled
        }
    }
}
