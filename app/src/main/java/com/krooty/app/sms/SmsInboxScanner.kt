package com.krooty.app.sms

import android.content.Context
import android.provider.Telephony
import com.krooty.app.data.KrootyRepository
import com.krooty.app.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SmsScanSummary(
    val totalRead: Int,
    val newStatements: Int,
    val autoMarkedPaid: Int
)

object SmsInboxScanner {

    /**
     * Scans the device SMS inbox for the last [daysBack] days in chronological order
     * so statement messages are processed before subsequent payment confirmations.
     */
    suspend fun scanInbox(
        context: Context,
        daysBack: Int = 180
    ): SmsScanSummary = withContext(Dispatchers.IO) {
        val repo = KrootyRepository(context)
        val cutoffMillis = System.currentTimeMillis() - daysBack.toLong() * 86_400_000L

        val messages = mutableListOf<Triple<String, String, Long>>()
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val selection = "${Telephony.Sms.DATE} >= ?"
        val selectionArgs = arrayOf(cutoffMillis.toString())
        val sortOrder = "${Telephony.Sms.DATE} ASC"

        try {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
                while (cursor.moveToNext()) {
                    val sender = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty() else ""
                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                    val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                    if (body.isNotBlank()) {
                        messages.add(Triple(sender, body, date))
                    }
                }
            }
        } catch (_: SecurityException) {
            return@withContext SmsScanSummary(0, 0, 0)
        }

        var newStatements = 0
        var autoPaid = 0
        for ((sender, body, date) in messages) {
            val outcome = repo.ingestSms(
                sender = sender,
                body = body,
                receivedMillis = date,
                forceReschedule = false
            )
            if (outcome.wasNew) newStatements++
            if (outcome.autoMarkedPaid) autoPaid++
        }

        repo.prefs.lastSmsScanMillis = System.currentTimeMillis()
        ReminderScheduler.rescheduleAll(context)

        SmsScanSummary(
            totalRead = messages.size,
            newStatements = newStatements,
            autoMarkedPaid = autoPaid
        )
    }
}
