package com.krooty.app.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {

    private val arabicMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun formatAmount(amount: Double, currency: String = "EGP"): String {
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        val currAr = when (currency.uppercase(Locale.ROOT)) {
            "EGP" -> "ج.م"
            "USD" -> "دولار"
            "EUR" -> "يورو"
            "SAR" -> "ريال"
            "AED" -> "درهم"
            else -> currency
        }
        return "${nf.format(amount)} $currAr"
    }

    fun formatArabicDate(date: LocalDate): String {
        val monthName = arabicMonths.getOrNull(date.monthValue - 1) ?: date.monthValue.toString()
        return "${date.dayOfMonth} $monthName ${date.year}"
    }

    fun formatShortArabicDate(date: LocalDate): String {
        val monthName = arabicMonths.getOrNull(date.monthValue - 1) ?: date.monthValue.toString()
        return "${date.dayOfMonth} $monthName"
    }

    fun formatDateTimeMillis(millis: Long): String {
        val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        return dt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.US))
    }

    fun formatHourMinute(hour: Int, minute: Int): String {
        val period = if (hour >= 12) "م" else "ص"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%d:%02d %s", h12, minute, period)
    }

    fun cardDisplayName(nickname: String, bankNameAr: String, last4: String): String {
        val base = nickname.ifBlank { bankNameAr }
        return if (last4.isNotBlank()) "$base •• $last4" else base
    }

    fun bankShortLabel(bankId: String): String {
        return when (bankId.lowercase(Locale.ROOT)) {
            "abk" -> "ABK"
            "hdb" -> "HDB"
            "bdc" -> "BDC"
            "cae" -> "CAE"
            "nxt" -> "NXT"
            "adcb" -> "ADCB"
            "nbe" -> "NBE"
            "bm" -> "BM"
            "cib" -> "CIB"
            "qnb" -> "QNB"
            "hsbc" -> "HSBC"
            "adib" -> "ADIB"
            "enbd" -> "ENBD"
            "fab" -> "FAB"
            "alex" -> "ALEX"
            else -> "CARD"
        }
    }

    fun relativeDaysLabel(daysRemaining: Long, isPaid: Boolean): String {
        if (isPaid) return "تم السداد"
        return when {
            daysRemaining < -1 -> "متأخر ${-daysRemaining} أيام"
            daysRemaining == -1L -> "متأخر يوم واحد"
            daysRemaining == 0L -> "النهارده آخر موعد!"
            daysRemaining == 1L -> "بكرة"
            daysRemaining == 2L -> "بعد يومين"
            daysRemaining in 3..10 -> "باقي $daysRemaining أيام"
            else -> "باقي $daysRemaining يوم"
        }
    }
}
