package ir.sarmaye.manager.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.sarmaye.manager.data.datastore.SettingsDataStore
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore
) {
    suspend fun rescheduleAll() {
        NotificationHelper.ensureChannel(context)
        val settings = settingsDataStore.getSettingsOnce()
        val times = listOf(
            settings.notificationTime1,
            settings.notificationTime2,
            settings.notificationTime3
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nowMillis = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        times.forEachIndexed { index, timeStr ->
            val parsedTime = parseTimeOrDefault(timeStr, defaultHour = listOf(8, 13, 20)[index])
            var triggerDateTime = today.atTime(parsedTime).atZone(zone)
            if (triggerDateTime.toInstant().toEpochMilli() <= nowMillis + 5_000L) {
                triggerDateTime = triggerDateTime.plusDays(1)
            }
            val triggerAt = triggerDateTime.toInstant().toEpochMilli()

            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra(ReminderReceiver.EXTRA_SLOT_INDEX, index)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                1000 + index,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }

            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }

        // Periodic WorkManager fallback every 6 hours
        val periodicRequest = PeriodicWorkRequestBuilder<ReminderWorker>(
            6, TimeUnit.HOURS
        ).build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "sarmaye_periodic_reminder_check",
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    private fun parseTimeOrDefault(value: String, defaultHour: Int): LocalTime {
        val parts = value.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: defaultHour
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return LocalTime.of(hour, minute)
    }
}
