package com.krooty.app.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.krooty.app.data.AppPreferences
import java.time.LocalDate

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // Backup check: only fire if we haven't already run the worker check today after the reminder hour
        val prefs = applicationContext.getSharedPreferences("krooty_worker_state", Context.MODE_PRIVATE)
        val appPrefs = AppPreferences(applicationContext)
        val todayStr = LocalDate.now().toString()
        val nowHour = java.time.LocalTime.now().hour

        if (nowHour >= appPrefs.reminderHour && prefs.getString("last_fired_date", "") != todayStr) {
            ReminderScheduler.evaluateAndNotify(applicationContext)
            prefs.edit().putString("last_fired_date", todayStr).apply()
        }
        return Result.success()
    }
}
