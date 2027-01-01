package com.krooty.app.sms

import android.content.Context
import android.provider.Telephony
import com.krooty.app.data.KrootyRepository
import com.krooty.app.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

data class SmsScanSummary(
    val totalRead: Int,
    val newStatements: Int,
    val autoMarkedPaid: Int,
    val startDate: LocalDate
)

object SmsInboxScanner {

    /**
     * Computes epoch millis for 00:00:00 on day 1 of the month containing [today].
     */
    fun currentMonthStartMillis(
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        return today.withDayOfMonth(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    /**
     * Computes the exact scan start date based on user preference (default: day 1 of the current month).
     */
    fun resolveScanStartDate(
        fromMonthStart: Boolean,
        customStartDay: Int = 1,
        today: LocalDate = LocalDate.now()
    ): LocalDate {
        if (!fromMonthStart) {
            return today.minusDays(60)
        }
        val clampedDay = customStartDay.coerceIn(1, 28)
        val candidate = today.withDayOfMonth(clampedDay)
        return if (candidate.isAfter(today)) {
            val prev = today.minusMonths(1)
            prev.withDayOfMonth(clampedDay.coerceAtMost(prev.lengthOfMonth()))
        } else {
            candidate
        }
    }

    /**
     * Scans the device SMS inbox starting from [startDate] (defaults to day 1 of the current month)
     * in chronological order so statement messages are processed before subsequent payment confirmations.
     */
    suspend fun scanInbox(
        context: Context,
        fromMonthStart: Boolean? = null,
        daysBackOverride: Int? = null
    ): SmsScanSummary = withContext(Dispatchers.IO) {
        val repo = KrootyRepository(context)
        val today = LocalDate.now()
        val zoneId = ZoneId.systemDefault()

        val startDate = when {
            daysBackOverride != null -> today.minusDays(daysBackOverride.toLong())
            else -> resolveScanStartDate(
                fromMonthStart = fromMonthStart ?: repo.prefs.scanFromMonthStart,
                customStartDay = repo.prefs.scanStartDay,
                today = today
            )
        }
        val cutoffMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()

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
            return@withContext SmsScanSummary(0, 0, 0, startDate)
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
            autoMarkedPaid = autoPaid,
            startDate = startDate
        )
    }
}
