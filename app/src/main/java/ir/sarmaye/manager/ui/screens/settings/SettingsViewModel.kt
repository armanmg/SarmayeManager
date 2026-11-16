package ir.sarmaye.manager.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.sarmaye.manager.data.backup.BackupManager
import ir.sarmaye.manager.data.datastore.AppSettings
import ir.sarmaye.manager.data.datastore.SettingsDataStore
import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.ThemeMode
import ir.sarmaye.manager.notifications.NotificationScheduler
import ir.sarmaye.manager.notifications.ReminderWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val backupManager: BackupManager,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun updateNotificationTime(slot: Int, timeStr: String) {
        viewModelScope.launch {
            val s = settings.value
            val t1 = if (slot == 1) timeStr else s.notificationTime1
            val t2 = if (slot == 2) timeStr else s.notificationTime2
            val t3 = if (slot == 3) timeStr else s.notificationTime3
            settingsDataStore.updateNotificationTimes(t1, t2, t3)
            notificationScheduler.rescheduleAll()
        }
    }

    fun updateReminderDaysBefore(days: Int) {
        viewModelScope.launch {
            settingsDataStore.updateReminderDaysBefore(days)
            notificationScheduler.rescheduleAll()
        }
    }

    fun updateDefaultCurrency(currency: Currency) {
        viewModelScope.launch {
            settingsDataStore.updateDefaultCurrency(currency)
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsDataStore.updateThemeMode(mode)
        }
    }

    fun updateAutoLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.updateAutoLockEnabled(enabled)
        }
    }

    fun changePin(currentPin: String, newPin: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val ok = settingsDataStore.verifyPin(currentPin)
            if (!ok) {
                onResult(false, "رمز فعلی اشتباه است")
                return@launch
            }
            if (newPin.length != 5 || !newPin.all { it.isDigit() }) {
                onResult(false, "رمز جدید باید ۵ رقم عددی باشد")
                return@launch
            }
            settingsDataStore.setPin(newPin)
            onResult(true, "رمز عبور با موفقیت تغییر یافت")
        }
    }

    fun triggerTestReminderNow() {
        val data = Data.Builder()
            .putInt(ReminderWorker.KEY_SLOT_INDEX, 0)
            .putBoolean(ReminderWorker.KEY_FROM_ALARM, false)
            .build()
        val req = OneTimeWorkRequestBuilder<ReminderWorker>().setInputData(data).build()
        WorkManager.getInstance(context).enqueue(req)
    }

    fun exportBackupToUri(uri: Uri, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val jsonText = backupManager.exportToJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonText.toByteArray(Charsets.UTF_8))
                    } ?: error("دسترسی به فایل ممکن نشد")
                }
                onResult(true, "فایل بکاپ با موفقیت ذخیره شد")
            } catch (e: Exception) {
                onResult(false, "خطا در تهیه بکاپ: ${e.message}")
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("خواندن فایل ممکن نشد")
                }
                backupManager.restoreFromJson(raw)
                notificationScheduler.rescheduleAll()
                onResult(true, "اطلاعات با موفقیت بازیابی شد")
            } catch (e: Exception) {
                onResult(false, "فایل بکاپ نامعتبر است: ${e.message}")
            }
        }
    }
}
