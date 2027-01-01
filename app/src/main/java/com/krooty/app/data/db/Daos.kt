package com.krooty.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class StatementWithCard(
    val statementId: Long,
    val cardId: Long,
    val bankId: String,
    val bankNameAr: String,
    val cardLast4: String,
    val nickname: String,
    val brandColorHex: Long,
    val customReminderDaysCsv: String?,
    val amountDue: Double,
    val minimumDue: Double?,
    val currency: String,
    val dueDateEpochDay: Long,
    val statementMonth: String,
    val isPaid: Boolean,
    val paidAt: Long?,
    val paidNote: String?,
    val rawSmsSender: String?,
    val rawSmsBody: String?,
    val isManual: Boolean,
    val createdAt: Long
)

@Dao
interface CardDao {
    @Query("SELECT * FROM cards ORDER BY bankNameAr ASC, cardLast4 ASC")
    fun observeAll(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards")
    suspend fun getAll(): List<CardEntity>

    @Query("SELECT * FROM cards WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CardEntity?

    @Query("SELECT * FROM cards WHERE bankId = :bankId AND cardLast4 = :last4 LIMIT 1")
    suspend fun findByBankAndLast4(bankId: String, last4: String): CardEntity?

    @Query("SELECT * FROM cards WHERE bankId = :bankId ORDER BY createdAt DESC LIMIT 1")
    suspend fun findLatestByBank(bankId: String): CardEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(card: CardEntity): Long

    @Update
    suspend fun update(card: CardEntity)

    @Delete
    suspend fun delete(card: CardEntity)
}

@Dao
interface StatementDao {
    @Query(
        """
        SELECT 
            s.id AS statementId,
            s.cardId AS cardId,
            c.bankId AS bankId,
            c.bankNameAr AS bankNameAr,
            c.cardLast4 AS cardLast4,
            c.nickname AS nickname,
            c.brandColorHex AS brandColorHex,
            c.customReminderDaysCsv AS customReminderDaysCsv,
            s.amountDue AS amountDue,
            s.minimumDue AS minimumDue,
            s.currency AS currency,
            s.dueDateEpochDay AS dueDateEpochDay,
            s.statementMonth AS statementMonth,
            s.isPaid AS isPaid,
            s.paidAt AS paidAt,
            s.paidNote AS paidNote,
            s.rawSmsSender AS rawSmsSender,
            s.rawSmsBody AS rawSmsBody,
            s.isManual AS isManual,
            s.createdAt AS createdAt
        FROM statements s
        INNER JOIN cards c ON c.id = s.cardId
        ORDER BY s.isPaid ASC, s.dueDateEpochDay ASC
        """
    )
    fun observeAllWithCard(): Flow<List<StatementWithCard>>

    @Query(
        """
        SELECT 
            s.id AS statementId,
            s.cardId AS cardId,
            c.bankId AS bankId,
            c.bankNameAr AS bankNameAr,
            c.cardLast4 AS cardLast4,
            c.nickname AS nickname,
            c.brandColorHex AS brandColorHex,
            c.customReminderDaysCsv AS customReminderDaysCsv,
            s.amountDue AS amountDue,
            s.minimumDue AS minimumDue,
            s.currency AS currency,
            s.dueDateEpochDay AS dueDateEpochDay,
            s.statementMonth AS statementMonth,
            s.isPaid AS isPaid,
            s.paidAt AS paidAt,
            s.paidNote AS paidNote,
            s.rawSmsSender AS rawSmsSender,
            s.rawSmsBody AS rawSmsBody,
            s.isManual AS isManual,
            s.createdAt AS createdAt
        FROM statements s
        INNER JOIN cards c ON c.id = s.cardId
        WHERE s.isPaid = 0
        ORDER BY s.dueDateEpochDay ASC
        """
    )
    suspend fun getUnpaidWithCard(): List<StatementWithCard>

    @Query("SELECT * FROM statements WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): StatementEntity?

    @Query("SELECT * FROM statements WHERE sourceSmsHash = :hash LIMIT 1")
    suspend fun findBySmsHash(hash: String): StatementEntity?

    @Query("SELECT * FROM statements WHERE cardId = :cardId AND statementMonth = :month LIMIT 1")
    suspend fun findByCardAndMonth(cardId: Long, month: String): StatementEntity?

    @Query("SELECT * FROM statements WHERE cardId = :cardId AND isPaid = 0 ORDER BY dueDateEpochDay ASC LIMIT 1")
    suspend fun findOldestUnpaidForCard(cardId: Long): StatementEntity?

    @Query("SELECT * FROM statements WHERE cardId = :cardId ORDER BY dueDateEpochDay DESC")
    fun observeByCard(cardId: Long): Flow<List<StatementEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(statement: StatementEntity): Long

    @Update
    suspend fun update(statement: StatementEntity)

    @Query("UPDATE statements SET isPaid = :isPaid, paidAt = :paidAt, paidNote = :note WHERE id = :id")
    suspend fun updatePaidStatus(id: Long, isPaid: Boolean, paidAt: Long?, note: String?)

    @Query("DELETE FROM statements WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SmsLogDao {
    @Query("SELECT * FROM sms_logs ORDER BY receivedAt DESC LIMIT 150")
    fun observeRecent(): Flow<List<SmsLogEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(log: SmsLogEntity): Long

    @Query("DELETE FROM sms_logs")
    suspend fun clearAll()
}
