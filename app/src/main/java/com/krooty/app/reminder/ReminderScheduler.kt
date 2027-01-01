package com.krooty.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.krooty.app.data.AppPreferences
import com.krooty.app.data.KrootyRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val DAILY_CHECK_REQUEST_CODE = 7701
    private const val WORK_NAME_DAILY = "krooty_daily_reminder_work"

    /**
     * Schedules both a precise daily AlarmManager trigger at the user's preferred time
     * and a resilient 12-hour WorkManager backup so reminders survive Doze and reboots.
     */
    fun rescheduleAll(context: Context) {
        val prefs = AppPreferences(context)
        scheduleDailyAlarm(context, prefs.reminderHour, prefs.reminderMinute)
        scheduleBackupWorker(context)
    }

    private fun scheduleDailyAlarm(context: Context, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_DAILY_CHECK
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_CHECK_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val now = LocalDateTime.now()
        var nextTrigger = LocalDateTime.of(now.toLocalDate(), java.time.LocalTime.of(hour, minute))
        if (!nextTrigger.isAfter(now)) {
            nextTrigger = nextTrigger.plusDays(1)
        }
        val triggerAtMillis = nextTrigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun scheduleSnooze(context: Context, statementId: Long, hoursDelay: Long = 6L) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_SINGLE_STATEMENT
            putExtra(NotificationHelper.EXTRA_STATEMENT_ID, statementId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (8000 + statementId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAtMillis = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(hoursDelay)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun scheduleBackupWorker(context: Context) {
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(12, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME_DAILY,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    /**
     * Evaluates every unpaid statement and fires notifications matching its reminder days
     * (default: 5 days before, 3 days before, due date, and daily follow-up if overdue).
     */
    suspend fun evaluateAndNotify(context: Context, forceOnlyStatementId: Long? = null) {
        val repo = KrootyRepository(context)
        val prefs = repo.prefs
        val today = LocalDate.now()
        val defaultDays = prefs.reminderDays
        val followUp = prefs.followUpIfUnpaid

        val unpaid = repo.getUnpaidStatements()
        for (item in unpaid) {
            if (forceOnlyStatementId != null && item.statementId != forceOnlyStatementId) continue

            val daysRemaining = NotificationHelper.computeDaysRemaining(item.dueDateEpochDay, today)
            val cardDays = AppPreferences.parseDaysCsv(item.customReminderDaysCsv).ifEmpty { defaultDays }

            val shouldNotify = if (forceOnlyStatementId != null) {
                true
            } else {
                (daysRemaining >= 0 && daysRemaining.toInt() in cardDays) ||
                    (daysRemaining < 0 && followUp && daysRemaining >= -14)
            }

            if (shouldNotify) {
                NotificationHelper.showDueReminder(context, item, daysRemaining)
            }
        }
    }
}
