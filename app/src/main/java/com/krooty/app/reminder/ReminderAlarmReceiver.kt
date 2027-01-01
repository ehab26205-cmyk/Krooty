package com.krooty.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_SINGLE_STATEMENT -> {
                        val statementId = intent.getLongExtra(NotificationHelper.EXTRA_STATEMENT_ID, -1L)
                        if (statementId > 0L) {
                            ReminderScheduler.evaluateAndNotify(context, forceOnlyStatementId = statementId)
                        }
                    }
                    else -> {
                        val todayStr = java.time.LocalDate.now().toString()
                        context.getSharedPreferences("krooty_worker_state", Context.MODE_PRIVATE)
                            .edit()
                            .putString("last_fired_date", todayStr)
                            .apply()
                        ReminderScheduler.evaluateAndNotify(context)
                        // Schedule the next day's alarm
                        ReminderScheduler.rescheduleAll(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_DAILY_CHECK = "com.krooty.app.ACTION_DAILY_CHECK"
        const val ACTION_SINGLE_STATEMENT = "com.krooty.app.ACTION_SINGLE_STATEMENT"
    }
}
