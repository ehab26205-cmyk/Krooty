package com.krooty.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.krooty.app.data.KrootyRepository
import com.krooty.app.reminder.NotificationHelper
import com.krooty.app.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        // Concatenate multi-part SMS from the same sender
        val grouped = messages.groupBy { it.displayOriginatingAddress.orEmpty() }
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = KrootyRepository(context)
                for ((sender, parts) in grouped) {
                    val body = parts.joinToString(separator = "") { it.displayMessageBody.orEmpty() }
                    val timestamp = parts.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()
                    if (body.isBlank()) continue

                    val outcome = repo.ingestSms(sender, body, timestamp, forceReschedule = true)
                    if (!repo.prefs.notifyOnNewSms) continue

                    if (outcome.wasNew && outcome.statementId != null) {
                        val amountText = outcome.parsed.amountDue?.let {
                            Formatters.formatAmount(it, outcome.parsed.currency)
                        } ?: "مبلغ غير محدد"
                        val dueText = outcome.parsed.dueDate?.let {
                            Formatters.formatArabicDate(it)
                        } ?: "راجع التطبيق"
                        NotificationHelper.showNewStatementNotification(
                            context = context,
                            statementId = outcome.statementId,
                            cardName = outcome.cardName ?: outcome.parsed.bank?.nameAr ?: sender,
                            amountText = amountText,
                            dueDateText = dueText
                        )
                    } else if (outcome.autoMarkedPaid && outcome.statementId != null) {
                        NotificationHelper.showAutoPaidNotification(
                            context = context,
                            statementId = outcome.statementId,
                            cardName = outcome.cardName ?: outcome.parsed.bank?.nameAr ?: sender
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
