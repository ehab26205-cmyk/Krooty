package com.krooty.app.data

import android.content.Context
import com.krooty.app.data.db.CardEntity
import com.krooty.app.data.db.KrootyDatabase
import com.krooty.app.data.db.SmsLogEntity
import com.krooty.app.data.db.StatementEntity
import com.krooty.app.data.db.StatementWithCard
import com.krooty.app.reminder.ReminderScheduler
import com.krooty.app.sms.BankSmsParser
import com.krooty.app.sms.ParsedSmsResult
import com.krooty.app.sms.ParsedSmsType
import com.krooty.app.sms.SupportedBanks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class SmsIngestOutcome(
    val parsed: ParsedSmsResult,
    val statementId: Long? = null,
    val cardName: String? = null,
    val wasNew: Boolean = false,
    val autoMarkedPaid: Boolean = false
)

class KrootyRepository(private val context: Context) {

    private val db = KrootyDatabase.getInstance(context)
    private val cardDao = db.cardDao()
    private val statementDao = db.statementDao()
    private val smsLogDao = db.smsLogDao()
    val prefs = AppPreferences(context)

    fun observeStatements(): Flow<List<StatementWithCard>> = statementDao.observeAllWithCard()
    fun observeCards(): Flow<List<CardEntity>> = cardDao.observeAll()
    fun observeSmsLogs(): Flow<List<SmsLogEntity>> = smsLogDao.observeRecent()

    suspend fun getUnpaidStatements(): List<StatementWithCard> = withContext(Dispatchers.IO) {
        statementDao.getUnpaidWithCard()
    }

    suspend fun getAllCards(): List<CardEntity> = withContext(Dispatchers.IO) {
        cardDao.getAll()
    }

    suspend fun saveCard(card: CardEntity): Long = withContext(Dispatchers.IO) {
        val id = if (card.id == 0L) {
            cardDao.insert(card)
        } else {
            cardDao.update(card)
            card.id
        }
        ReminderScheduler.rescheduleAll(context)
        id
    }

    suspend fun deleteCard(card: CardEntity) = withContext(Dispatchers.IO) {
        cardDao.delete(card)
        ReminderScheduler.rescheduleAll(context)
    }

    suspend fun addManualStatement(
        cardId: Long,
        amountDue: Double,
        minimumDue: Double?,
        currency: String,
        dueDate: LocalDate,
        note: String? = null
    ): Long = withContext(Dispatchers.IO) {
        val month = YearMonth.from(dueDate).toString()
        val id = statementDao.insert(
            StatementEntity(
                cardId = cardId,
                amountDue = amountDue,
                minimumDue = minimumDue,
                currency = currency,
                dueDateEpochDay = dueDate.toEpochDay(),
                statementMonth = month,
                isPaid = false,
                paidNote = note,
                sourceSmsHash = "manual_${cardId}_${dueDate.toEpochDay()}_${System.currentTimeMillis()}",
                isManual = true
            )
        )
        ReminderScheduler.rescheduleAll(context)
        id
    }

    suspend fun setStatementPaid(statementId: Long, isPaid: Boolean, note: String? = null) =
        withContext(Dispatchers.IO) {
            statementDao.updatePaidStatus(
                id = statementId,
                isPaid = isPaid,
                paidAt = if (isPaid) System.currentTimeMillis() else null,
                note = note
            )
            ReminderScheduler.rescheduleAll(context)
        }

    suspend fun deleteStatement(statementId: Long) = withContext(Dispatchers.IO) {
        statementDao.deleteById(statementId)
        ReminderScheduler.rescheduleAll(context)
    }

    suspend fun clearSmsLogs() = withContext(Dispatchers.IO) {
        smsLogDao.clearAll()
    }

    /**
     * Parses a single SMS message and persists statement / payment updates.
     */
    suspend fun ingestSms(
        sender: String,
        body: String,
        receivedMillis: Long = System.currentTimeMillis(),
        forceReschedule: Boolean = true
    ): SmsIngestOutcome = withContext(Dispatchers.IO) {
        val receivedDate = Instant.ofEpochMilli(receivedMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val customAliases = prefs.getCustomAliases()
        val parsed = BankSmsParser.parse(sender, body, receivedDate, customAliases)

        var statementId: Long? = null
        var cardName: String? = null
        var wasNew = false
        var autoMarkedPaid = false

        when (parsed.type) {
            ParsedSmsType.STATEMENT -> {
                val bank = parsed.bank ?: SupportedBanks.findById("other")!!
                val dueDate = parsed.dueDate ?: run {
                    // If SMS lacked explicit due date, estimate using card's default due day or +20 days
                    val existing = findOrNullCard(bank.id, parsed.cardLast4)
                    val defaultDay = existing?.defaultDueDay
                    if (defaultDay != null) {
                        val candidate = receivedDate.withDayOfMonth(
                            defaultDay.coerceAtMost(receivedDate.lengthOfMonth())
                        )
                        if (candidate.isBefore(receivedDate)) {
                            val next = receivedDate.plusMonths(1)
                            next.withDayOfMonth(defaultDay.coerceAtMost(next.lengthOfMonth()))
                        } else {
                            candidate
                        }
                    } else {
                        receivedDate.plusDays(20)
                    }
                }
                val amount = parsed.amountDue ?: 0.0
                if (amount > 0.0) {
                    val card = getOrCreateCard(bank.id, bank.nameAr, parsed.cardLast4, bank.colorHex)
                    cardName = card.displayTitle()
                    val existingByHash = statementDao.findBySmsHash(parsed.messageHash)
                    if (existingByHash == null) {
                        val month = YearMonth.from(dueDate).toString()
                        val existingMonth = statementDao.findByCardAndMonth(card.id, month)
                        if (existingMonth != null && !existingMonth.isManual) {
                            // Update statement if a newer SMS for the same card & month arrives
                            val shouldUpdate = existingMonth.createdAt <= receivedMillis
                            if (shouldUpdate) {
                                statementDao.update(
                                    existingMonth.copy(
                                        amountDue = amount,
                                        minimumDue = parsed.minimumDue ?: existingMonth.minimumDue,
                                        currency = parsed.currency,
                                        dueDateEpochDay = dueDate.toEpochDay(),
                                        sourceSmsHash = parsed.messageHash,
                                        rawSmsSender = sender,
                                        rawSmsBody = body
                                    )
                                )
                            }
                            statementId = existingMonth.id
                        } else {
                            val insertedId = statementDao.insert(
                                StatementEntity(
                                    cardId = card.id,
                                    amountDue = amount,
                                    minimumDue = parsed.minimumDue,
                                    currency = parsed.currency,
                                    dueDateEpochDay = dueDate.toEpochDay(),
                                    statementMonth = month,
                                    isPaid = false,
                                    sourceSmsHash = parsed.messageHash,
                                    rawSmsSender = sender,
                                    rawSmsBody = body,
                                    isManual = false,
                                    createdAt = receivedMillis
                                )
                            )
                            if (insertedId > 0L) {
                                statementId = insertedId
                                wasNew = true
                            }
                        }
                    } else {
                        statementId = existingByHash.id
                    }
                }
            }

            ParsedSmsType.PAYMENT -> {
                val bank = parsed.bank
                if (bank != null) {
                    val card = findOrNullCard(bank.id, parsed.cardLast4)
                    if (card != null) {
                        cardName = card.displayTitle()
                        val unpaid = statementDao.findOldestUnpaidForCard(card.id)
                        if (unpaid != null && prefs.autoMarkPaidFromSms) {
                            val coversFull = parsed.paymentAmount == null ||
                                parsed.paymentAmount >= (unpaid.amountDue * 0.95)
                            if (coversFull) {
                                statementDao.updatePaidStatus(
                                    id = unpaid.id,
                                    isPaid = true,
                                    paidAt = receivedMillis,
                                    note = "تم التأكيد تلقائياً من رسالة سداد البنك"
                                )
                                statementId = unpaid.id
                                autoMarkedPaid = true
                            } else {
                                // Partial / minimum payment received
                                val note = "تم رصد دفعة جزئية: ${String.format("%.2f", parsed.paymentAmount)} ${parsed.currency}"
                                statementDao.updatePaidStatus(
                                    id = unpaid.id,
                                    isPaid = false,
                                    paidAt = null,
                                    note = note
                                )
                                statementId = unpaid.id
                            }
                        }
                    }
                }
            }

            else -> Unit
        }

        smsLogDao.insert(
            SmsLogEntity(
                messageHash = parsed.messageHash,
                sender = sender,
                body = body,
                receivedAt = receivedMillis,
                parsedType = parsed.type.name,
                matchedBankId = parsed.bank?.id,
                confidence = parsed.confidence,
                linkedStatementId = statementId
            )
        )

        if (forceReschedule && (wasNew || autoMarkedPaid)) {
            ReminderScheduler.rescheduleAll(context)
        }

        SmsIngestOutcome(
            parsed = parsed,
            statementId = statementId,
            cardName = cardName,
            wasNew = wasNew,
            autoMarkedPaid = autoMarkedPaid
        )
    }

    private suspend fun findOrNullCard(bankId: String, last4: String?): CardEntity? {
        if (!last4.isNullOrBlank()) {
            cardDao.findByBankAndLast4(bankId, last4)?.let { return it }
        }
        return cardDao.findLatestByBank(bankId)
    }

    private suspend fun getOrCreateCard(
        bankId: String,
        bankNameAr: String,
        last4: String?,
        colorHex: Long
    ): CardEntity {
        val cleanLast4 = last4.orEmpty()
        if (cleanLast4.isNotEmpty()) {
            cardDao.findByBankAndLast4(bankId, cleanLast4)?.let { return it }
            // Reuse a bank card that has no last4 yet
            val latest = cardDao.findLatestByBank(bankId)
            if (latest != null && latest.cardLast4.isBlank()) {
                val updated = latest.copy(cardLast4 = cleanLast4)
                cardDao.update(updated)
                return updated
            }
        } else {
            cardDao.findLatestByBank(bankId)?.let { return it }
        }
        val newCard = CardEntity(
            bankId = bankId,
            bankNameAr = bankNameAr,
            cardLast4 = cleanLast4,
            brandColorHex = colorHex
        )
        val id = cardDao.insert(newCard)
        return newCard.copy(id = id)
    }

    /**
     * Loads realistic sample data for the user's 5 banks so they can preview reminders & UI immediately.
     */
    suspend fun loadSampleEgyptianCards() = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        val samples = listOf(
            Triple("ABK", "Dear Customer, your ABK credit card ending with 4582 statement balance is EGP 8,450.00. Min due EGP 422.50. Payment due date is ${today.plusDays(2)}.", 2),
            Triple("HDB", "عميلنا العزيز، تم إصدار كشف حساب بطاقة الائتمان المنتهية بـ 7714 بمبلغ مستحق 5,200.00 ج.م والحد الأدنى 260.00 ج.م وتاريخ الاستحقاق ${today.plusDays(5)}.", 5),
            Triple("BDC", "Banque du Caire: Credit Card ****3309 total amount due EGP 12,780.50, min payment EGP 639.00 due on ${today.plusDays(9)}. Please pay on time.", 9),
            Triple("CAE", "Credit Agricole: Your card ending 9021 statement is issued. Total due: EGP 3,900.00. Minimum due: EGP 195.00. Due before ${today.plusDays(14)}.", 14),
            Triple("BankNXT", "بنك نكست: إجمالي المبلغ المستحق لبطاقتك رقم 6140 هو 6,150.00 ج.م، الحد الأدنى للسداد 307.50 ج.م، آخر موعد للسداد ${today.minusDays(1)}.", -1),
            Triple("8159", "ADCB: Your credit card ending with 5520 total amount due EGP 4,320.00, min due EGP 216.00. Due date is ${today.plusDays(6)}.", 6)
        )
        for ((sender, body, offsetDays) in samples) {
            ingestSms(
                sender = sender,
                body = body,
                receivedMillis = System.currentTimeMillis() - (20L - offsetDays) * 3_600_000L,
                forceReschedule = false
            )
        }
        ReminderScheduler.rescheduleAll(context)
    }

    private fun CardEntity.displayTitle(): String {
        val base = nickname.ifBlank { bankNameAr }
        return if (cardLast4.isNotBlank()) "$base •• $cardLast4" else base
    }
}
