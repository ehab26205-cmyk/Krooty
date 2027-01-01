package com.krooty.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bankId: String,
    val bankNameAr: String,
    val cardLast4: String = "",
    val nickname: String = "",
    val defaultDueDay: Int? = null,
    val customReminderDaysCsv: String? = null, // e.g. "5,3,0" or null to use global default
    val brandColorHex: Long = 0xFF0E6F5E,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "statements",
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["cardId"]),
        Index(value = ["sourceSmsHash"], unique = true)
    ]
)
data class StatementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: Long,
    val amountDue: Double,
    val minimumDue: Double? = null,
    val currency: String = "EGP",
    val dueDateEpochDay: Long,
    val statementMonth: String, // "YYYY-MM"
    val isPaid: Boolean = false,
    val paidAt: Long? = null,
    val paidNote: String? = null,
    val sourceSmsHash: String? = null,
    val rawSmsSender: String? = null,
    val rawSmsBody: String? = null,
    val isManual: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sms_logs",
    indices = [Index(value = ["messageHash"], unique = true)]
)
data class SmsLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val messageHash: String,
    val sender: String,
    val body: String,
    val receivedAt: Long,
    val parsedType: String, // STATEMENT, PAYMENT, IGNORED, UNMATCHED
    val matchedBankId: String? = null,
    val confidence: Int = 0,
    val linkedStatementId: Long? = null
)
