package com.krooty.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

/**
 * Lightweight local preferences stored strictly on-device.
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("krooty_prefs", Context.MODE_PRIVATE)

    var reminderDays: List<Int>
        get() {
            val raw = prefs.getString(KEY_REMINDER_DAYS, "5,3,0") ?: "5,3,0"
            return parseDaysCsv(raw).ifEmpty { listOf(5, 3, 0) }
        }
        set(value) {
            val csv = value.filter { it >= 0 }.distinct().sortedDescending().joinToString(",")
            prefs.edit().putString(KEY_REMINDER_DAYS, csv.ifBlank { "5,3,0" }).apply()
        }

    var reminderHour: Int
        get() = prefs.getInt(KEY_REMINDER_HOUR, 10)
        set(value) = prefs.edit().putInt(KEY_REMINDER_HOUR, value.coerceIn(7, 22)).apply()

    var reminderMinute: Int
        get() = prefs.getInt(KEY_REMINDER_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_REMINDER_MINUTE, value.coerceIn(0, 59)).apply()

    var followUpIfUnpaid: Boolean
        get() = prefs.getBoolean(KEY_FOLLOW_UP_UNPAID, true)
        set(value) = prefs.edit().putBoolean(KEY_FOLLOW_UP_UNPAID, value).apply()

    var autoMarkPaidFromSms: Boolean
        get() = prefs.getBoolean(KEY_AUTO_MARK_PAID, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_MARK_PAID, value).apply()

    var notifyOnNewSms: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY_NEW_SMS, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFY_NEW_SMS, value).apply()

    var lastSmsScanMillis: Long
        get() = prefs.getLong(KEY_LAST_SMS_SCAN, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SMS_SCAN, value).apply()

    var scanFromMonthStart: Boolean
        get() = prefs.getBoolean(KEY_SCAN_FROM_MONTH_START, true)
        set(value) = prefs.edit().putBoolean(KEY_SCAN_FROM_MONTH_START, value).apply()

    var scanStartDay: Int
        get() = prefs.getInt(KEY_SCAN_START_DAY, 1).coerceIn(1, 28)
        set(value) = prefs.edit().putInt(KEY_SCAN_START_DAY, value.coerceIn(1, 28)).apply()

    fun getCustomAliases(): Map<String, String> {
        val raw = prefs.getString(KEY_CUSTOM_ALIASES, "{}") ?: "{}"
        return try {
            val json = JSONObject(raw)
            val result = mutableMapOf<String, String>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = json.optString(key)
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun addCustomAlias(senderAlias: String, bankId: String) {
        val current = getCustomAliases().toMutableMap()
        current[senderAlias.trim().uppercase()] = bankId
        saveCustomAliases(current)
    }

    fun removeCustomAlias(senderAlias: String) {
        val current = getCustomAliases().toMutableMap()
        current.remove(senderAlias.trim().uppercase())
        saveCustomAliases(current)
    }

    private fun saveCustomAliases(map: Map<String, String>) {
        val json = JSONObject()
        map.forEach { (k, v) -> json.put(k, v) }
        prefs.edit().putString(KEY_CUSTOM_ALIASES, json.toString()).apply()
    }

    companion object {
        private const val KEY_REMINDER_DAYS = "reminder_days"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private const val KEY_FOLLOW_UP_UNPAID = "follow_up_unpaid"
        private const val KEY_AUTO_MARK_PAID = "auto_mark_paid"
        private const val KEY_NOTIFY_NEW_SMS = "notify_new_sms"
        private const val KEY_LAST_SMS_SCAN = "last_sms_scan"
        private const val KEY_SCAN_FROM_MONTH_START = "scan_from_month_start"
        private const val KEY_SCAN_START_DAY = "scan_start_day"
        private const val KEY_CUSTOM_ALIASES = "custom_aliases"

        fun parseDaysCsv(csv: String?): List<Int> {
            if (csv.isNullOrBlank()) return emptyList()
            return csv.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 0..30 }
                .distinct()
                .sortedDescending()
        }
    }
}
