package ir.sarmaye.manager.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ir.sarmaye.manager.MainActivity
import ir.sarmaye.manager.R
import ir.sarmaye.manager.data.local.entity.InvestmentWithDetails
import ir.sarmaye.manager.domain.util.formatCurrencyFa
import ir.sarmaye.manager.domain.util.formatRemainingDaysFa

object NotificationHelper {
    const val CHANNEL_ID = "sarmaye_payment_reminders"
    const val EXTRA_INVESTMENT_ID = "extra_investment_id"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "یادآور سررسید پرداخت‌ها",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "یادآوری سررسید دوره‌های سرمایه‌گذاری مشتریان"
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun showDueReminder(
        context: Context,
        item: InvestmentWithDetails,
        daysRemaining: Long,
        slotIndex: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_INVESTMENT_ID, item.investment.id)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            (item.investment.id.toInt() * 10) + slotIndex,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val amountText = formatCurrencyFa(item.investment.principalAmount, item.investment.currency)
        val body = when {
            daysRemaining == 0L ->
                "امروز سررسید حساب ${item.customer.name} است - مبلغ: $amountText"
            daysRemaining < 0L ->
                "سررسید حساب ${item.customer.name} (${formatRemainingDaysFa(daysRemaining)}) - مبلغ: $amountText"
            else ->
                "${formatRemainingDaysFa(daysRemaining)} تا سررسید حساب ${item.customer.name} - مبلغ: $amountText"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("یادآوری پرداخت")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(
            (item.investment.id.toInt() * 10) + slotIndex,
            notification
        )
    }
}
