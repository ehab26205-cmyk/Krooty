package com.krooty.app.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.krooty.app.MainActivity
import com.krooty.app.R
import com.krooty.app.data.db.StatementWithCard
import com.krooty.app.util.Formatters
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object NotificationHelper {

    const val CHANNEL_REMINDERS = "krooty_due_reminders"
    const val CHANNEL_SMS_ALERTS = "krooty_sms_alerts"

    const val ACTION_MARK_PAID = "com.krooty.app.ACTION_MARK_PAID"
    const val ACTION_SNOOZE = "com.krooty.app.ACTION_SNOOZE"
    const val EXTRA_STATEMENT_ID = "extra_statement_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.notif_channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_reminders_desc)
            enableVibration(true)
        }

        val smsChannel = NotificationChannel(
            CHANNEL_SMS_ALERTS,
            context.getString(R.string.notif_channel_sms_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_sms_desc)
        }

        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(smsChannel)
    }

    fun showDueReminder(
        context: Context,
        statement: StatementWithCard,
        daysRemaining: Long
    ) {
        createChannels(context)
        val notificationId = (10_000L + statement.statementId).toInt()
        val cardTitle = Formatters.cardDisplayName(statement.nickname, statement.bankNameAr, statement.cardLast4)
        val amountText = Formatters.formatAmount(statement.amountDue, statement.currency)
        val minText = statement.minimumDue?.let {
            " (الحد الأدنى: ${Formatters.formatAmount(it, statement.currency)})"
        }.orEmpty()
        val dueDate = LocalDate.ofEpochDay(statement.dueDateEpochDay)
        val dueDateText = Formatters.formatArabicDate(dueDate)

        val (title, body) = when {
            daysRemaining < 0 -> {
                val overdueDays = -daysRemaining
                "تأخر سداد $cardTitle ($overdueDays يوم)!" to
                    "لسه ما أكدتش سداد مبلغ $amountText$minText. كان موعده $dueDateText. سددت ولا لسه؟"
            }
            daysRemaining == 0L -> {
                "النهارده آخر موعد سداد $cardTitle!" to
                    "المبلغ المستحق: $amountText$minText. هل قمت بالسداد النهارده؟"
            }
            daysRemaining == 1L -> {
                "بكرة موعد سداد $cardTitle" to
                    "المبلغ المستحق: $amountText$minText — تاريخ الاستحقاق $dueDateText. اتأكد إنك سددت أو جهّز الدفع."
            }
            else -> {
                "باقي $daysRemaining أيام على سداد $cardTitle" to
                    "المبلغ المستحق: $amountText$minText — قبل $dueDateText. هل سددت بالفعل؟"
            }
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_STATEMENT_ID, statement.statementId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markPaidIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 100_000,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_MARK_PAID
                putExtra(EXTRA_STATEMENT_ID, statement.statementId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 200_000,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_SNOOZE
                putExtra(EXTRA_STATEMENT_ID, statement.statementId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "تم السداد ✓", markPaidIntent)
            .addAction(0, "فكّرني بعدين", snoozeIntent)
            .build()

        safeNotify(context, notificationId, notification)
    }

    fun showNewStatementNotification(
        context: Context,
        statementId: Long,
        cardName: String,
        amountText: String,
        dueDateText: String
    ) {
        createChannels(context)
        val notificationId = (30_000L + statementId).toInt()
        val body = "المبلغ المستحق: $amountText — آخر موعد للسداد: $dueDateText"
        val openIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_SMS_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("تم رصد كشف حساب جديد: $cardName")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        safeNotify(context, notificationId, notification)
    }

    fun showAutoPaidNotification(
        context: Context,
        statementId: Long,
        cardName: String
    ) {
        createChannels(context)
        val notificationId = (40_000L + statementId).toInt()
        val notification = NotificationCompat.Builder(context, CHANNEL_SMS_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("تم تأكيد سداد $cardName ✓")
            .setContentText("رصدنا رسالة سداد من البنك وعلّمنا الاستحقاق كمدفوع وتم إيقاف تنبيهاته.")
            .setAutoCancel(true)
            .build()
        safeNotify(context, notificationId, notification)
    }

    fun showTestReminder(context: Context) {
        createChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("تجربة تنبيه كروتي")
            .setContentText("ممتاز! التنبيهات شغالة وهتفكّرك قبل كل موعد استحقاق عشان تتأكد إنك سددت.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        safeNotify(context, 99999, notification)
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    private fun safeNotify(context: Context, id: Int, notification: android.app.Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted yet on Android 13+
        }
    }

    fun computeDaysRemaining(dueDateEpochDay: Long, today: LocalDate = LocalDate.now()): Long {
        return ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(dueDateEpochDay))
    }
}
