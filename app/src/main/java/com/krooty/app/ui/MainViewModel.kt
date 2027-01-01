package com.krooty.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krooty.app.data.KrootyRepository
import com.krooty.app.data.db.CardEntity
import com.krooty.app.data.db.SmsLogEntity
import com.krooty.app.data.db.StatementWithCard
import com.krooty.app.reminder.NotificationHelper
import com.krooty.app.reminder.ReminderScheduler
import com.krooty.app.sms.BankSmsParser
import com.krooty.app.sms.ParsedSmsResult
import com.krooty.app.sms.SmsInboxScanner
import com.krooty.app.sms.SupportedBanks
import com.krooty.app.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class SettingsUiState(
    val reminderDays: List<Int> = listOf(5, 3, 0),
    val reminderHour: Int = 10,
    val reminderMinute: Int = 0,
    val followUpIfUnpaid: Boolean = true,
    val autoMarkPaidFromSms: Boolean = true,
    val notifyOnNewSms: Boolean = true,
    val scanFromMonthStart: Boolean = true,
    val scanStartDay: Int = 1,
    val lastSmsScanMillis: Long = 0L,
    val customAliases: Map<String, String> = emptyMap()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = KrootyRepository(application)
    private val prefs = repo.prefs

    val statements: StateFlow<List<StatementWithCard>> = repo.observeStatements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cards: StateFlow<List<CardEntity>> = repo.observeCards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val smsLogs: StateFlow<List<SmsLogEntity>> = repo.observeSmsLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<SettingsUiState> = _settings.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _testParseResult = MutableStateFlow<ParsedSmsResult?>(null)
    val testParseResult: StateFlow<ParsedSmsResult?> = _testParseResult.asStateFlow()

    private fun loadSettings(): SettingsUiState = SettingsUiState(
        reminderDays = prefs.reminderDays,
        reminderHour = prefs.reminderHour,
        reminderMinute = prefs.reminderMinute,
        followUpIfUnpaid = prefs.followUpIfUnpaid,
        autoMarkPaidFromSms = prefs.autoMarkPaidFromSms,
        notifyOnNewSms = prefs.notifyOnNewSms,
        scanFromMonthStart = prefs.scanFromMonthStart,
        scanStartDay = prefs.scanStartDay,
        lastSmsScanMillis = prefs.lastSmsScanMillis,
        customAliases = prefs.getCustomAliases()
    )

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun scanSmsInbox(daysBackOverride: Int? = null) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val summary = SmsInboxScanner.scanInbox(
                    context = getApplication(),
                    daysBackOverride = daysBackOverride
                )
                val startText = Formatters.formatArabicDate(summary.startDate)
                _settings.value = loadSettings()
                _feedbackMessage.value = when {
                    summary.totalRead == 0 ->
                        "مفيش رسائل اتقرت بدايةً من $startText — اتأكد من إذن قراءة الرسايل أو جرّب فحص آخر 60 يوم من الإعدادات."
                    summary.newStatements > 0 || summary.autoMarkedPaid > 0 ->
                        "تم فحص ${summary.totalRead} رسالة من $startText: رصدنا ${summary.newStatements} كشف جديد و${summary.autoMarkedPaid} عملية سداد."
                    else ->
                        "تم فحص ${summary.totalRead} رسالة من $startText — كل الاستحقاقات محدثة."
                }
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun toggleStatementPaid(statement: StatementWithCard) {
        viewModelScope.launch {
            val newPaid = !statement.isPaid
            repo.setStatementPaid(
                statementId = statement.statementId,
                isPaid = newPaid,
                note = if (newPaid) "تم التأكيد يدوياً" else null
            )
            _feedbackMessage.value = if (newPaid) {
                "تم تعليم ${statement.bankNameAr} كمدفوع ✓"
            } else {
                "تم إعادة ${statement.bankNameAr} كمستحق"
            }
        }
    }

    fun deleteStatement(statementId: Long) {
        viewModelScope.launch {
            repo.deleteStatement(statementId)
            _feedbackMessage.value = "تم حذف الاستحقاق"
        }
    }

    fun addManualStatement(
        cardId: Long,
        amountDue: Double,
        minimumDue: Double?,
        currency: String,
        dueDate: LocalDate,
        note: String?
    ) {
        viewModelScope.launch {
            repo.addManualStatement(cardId, amountDue, minimumDue, currency, dueDate, note)
            _feedbackMessage.value = "تم إضافة الاستحقاق وتفعيل التنبيهات ✓"
        }
    }

    fun saveCard(
        id: Long = 0,
        bankId: String,
        last4: String,
        nickname: String,
        defaultDueDay: Int?,
        customReminderDaysCsv: String?
    ) {
        viewModelScope.launch {
            val bank = SupportedBanks.findById(bankId) ?: SupportedBanks.findById("other")!!
            repo.saveCard(
                CardEntity(
                    id = id,
                    bankId = bank.id,
                    bankNameAr = bank.nameAr,
                    cardLast4 = last4.filter { it.isDigit() }.takeLast(4),
                    nickname = nickname.trim(),
                    defaultDueDay = defaultDueDay?.takeIf { it in 1..31 },
                    customReminderDaysCsv = customReminderDaysCsv?.trim()?.takeIf { it.isNotBlank() },
                    brandColorHex = bank.colorHex
                )
            )
            _feedbackMessage.value = if (id == 0L) "تم إضافة الكارت بنجاح" else "تم تحديث بيانات الكارت"
        }
    }

    fun deleteCard(card: CardEntity) {
        viewModelScope.launch {
            repo.deleteCard(card)
            _feedbackMessage.value = "تم حذف الكارت"
        }
    }

    fun previewSms(sender: String, body: String) {
        _testParseResult.value = BankSmsParser.parse(
            sender = sender,
            body = body,
            receivedDate = LocalDate.now(),
            customAliases = prefs.getCustomAliases()
        )
    }

    fun clearTestPreview() {
        _testParseResult.value = null
    }

    fun ingestPastedSms(sender: String, body: String) {
        viewModelScope.launch {
            val outcome = repo.ingestSms(sender, body, System.currentTimeMillis(), forceReschedule = true)
            _testParseResult.value = outcome.parsed
            _feedbackMessage.value = when {
                outcome.wasNew -> "تم حفظ كشف الحساب الجديد وتفعيل تنبيهاته ✓"
                outcome.autoMarkedPaid -> "تم رصد رسالة السداد وتعليم الاستحقاق كمدفوع ✓"
                outcome.statementId != null -> "تم تحديث الكشف الموجود لنفس الشهر"
                else -> "الرسالة لم تُصنّف ككشف حساب أو سداد — جرّب تعديل النص أو ربط اسم المرسل."
            }
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            repo.loadSampleEgyptianCards()
            _feedbackMessage.value = "تم تحميل أمثلة لكروتك الستة (ABK, HDB, BDC, CAE, NXT, ADCB)"
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repo.clearSmsLogs()
            _feedbackMessage.value = "تم مسح سجل الرسايل"
        }
    }

    fun toggleReminderDay(day: Int) {
        val current = prefs.reminderDays.toMutableList()
        if (current.contains(day)) {
            if (current.size > 1) current.remove(day)
        } else {
            current.add(day)
        }
        prefs.reminderDays = current
        _settings.value = loadSettings()
        ReminderScheduler.rescheduleAll(getApplication())
    }

    fun updateReminderTime(hour: Int, minute: Int) {
        prefs.reminderHour = hour
        prefs.reminderMinute = minute
        _settings.value = loadSettings()
        ReminderScheduler.rescheduleAll(getApplication())
        _feedbackMessage.value = "تم تحديث موعد التنبيه اليومي"
    }

    fun setFollowUpIfUnpaid(enabled: Boolean) {
        prefs.followUpIfUnpaid = enabled
        _settings.value = loadSettings()
        ReminderScheduler.rescheduleAll(getApplication())
    }

    fun setAutoMarkPaid(enabled: Boolean) {
        prefs.autoMarkPaidFromSms = enabled
        _settings.value = loadSettings()
    }

    fun setNotifyOnNewSms(enabled: Boolean) {
        prefs.notifyOnNewSms = enabled
        _settings.value = loadSettings()
    }

    fun setScanFromMonthStart(enabled: Boolean) {
        prefs.scanFromMonthStart = enabled
        _settings.value = loadSettings()
    }

    fun addCustomAlias(alias: String, bankId: String) {
        if (alias.isBlank()) return
        prefs.addCustomAlias(alias, bankId)
        _settings.value = loadSettings()
        _feedbackMessage.value = "تم ربط المرسل '$alias' بالبنك"
    }

    fun removeCustomAlias(alias: String) {
        prefs.removeCustomAlias(alias)
        _settings.value = loadSettings()
    }

    fun sendTestNotification() {
        NotificationHelper.showTestReminder(getApplication())
        _feedbackMessage.value = "تم إرسال إشعار تجريبي"
    }

    fun runReminderCheckNow() {
        viewModelScope.launch {
            ReminderScheduler.evaluateAndNotify(getApplication())
            _feedbackMessage.value = "تم فحص الاستحقاقات وإرسال التنبيهات المستحقة حالياً"
        }
    }
}
