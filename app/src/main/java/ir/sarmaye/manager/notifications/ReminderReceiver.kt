package ir.sarmaye.manager.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slotIndex = intent.getIntExtra(EXTRA_SLOT_INDEX, 0)
        val inputData = Data.Builder()
            .putInt(ReminderWorker.KEY_SLOT_INDEX, slotIndex)
            .putBoolean(ReminderWorker.KEY_FROM_ALARM, true)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(inputData)
            .build()

        WorkManager.getInstance(context).enqueue(request)
    }

    companion object {
        const val EXTRA_SLOT_INDEX = "extra_slot_index"
    }
}
