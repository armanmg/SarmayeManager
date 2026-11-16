package ir.sarmaye.manager.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import ir.sarmaye.manager.data.datastore.SettingsDataStore
import ir.sarmaye.manager.data.repository.SarmayeRepository
import ir.sarmaye.manager.domain.util.PersianDate

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: SarmayeRepository,
    private val settingsDataStore: SettingsDataStore,
    private val notificationScheduler: NotificationScheduler
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val slotIndex = inputData.getInt(KEY_SLOT_INDEX, 0)
        val fromAlarm = inputData.getBoolean(KEY_FROM_ALARM, false)

        val settings = settingsDataStore.getSettingsOnce()
        val activeInvestments = repository.getActiveInvestmentsOnce()
        val today = PersianDate.today()

        activeInvestments.forEach { item ->
            val dueDate = PersianDate.fromEpochMillis(item.investment.endDate)
            val daysRemaining = today.daysUntil(dueDate)

            val shouldNotifyToday = daysRemaining <= 0L // due today or overdue -> 3 times/day
            val shouldNotifyAdvance = daysRemaining in 1L..settings.reminderDaysBefore.toLong() && slotIndex == 0

            if (shouldNotifyToday || (fromAlarm && shouldNotifyAdvance)) {
                NotificationHelper.showDueReminder(
                    context = applicationContext,
                    item = item,
                    daysRemaining = daysRemaining,
                    slotIndex = slotIndex
                )
            }
        }

        if (fromAlarm) {
            notificationScheduler.rescheduleAll()
        }

        return Result.success()
    }

    companion object {
        const val KEY_SLOT_INDEX = "key_slot_index"
        const val KEY_FROM_ALARM = "key_from_alarm"
    }
}
