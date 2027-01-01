package com.krooty.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.krooty.app.data.KrootyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val statementId = intent.getLongExtra(NotificationHelper.EXTRA_STATEMENT_ID, -1L)
        val notificationId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1)
        if (statementId <= 0L) return

        if (notificationId > 0) {
            NotificationHelper.cancelNotification(context, notificationId)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    NotificationHelper.ACTION_MARK_PAID -> {
                        KrootyRepository(context).setStatementPaid(
                            statementId = statementId,
                            isPaid = true,
                            note = "تم التأكيد من الإشعار"
                        )
                    }
                    NotificationHelper.ACTION_SNOOZE -> {
                        ReminderScheduler.scheduleSnooze(context, statementId, hoursDelay = 6L)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
