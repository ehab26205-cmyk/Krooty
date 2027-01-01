package com.krooty.app.sms

import java.security.MessageDigest
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

enum class ParsedSmsType {
    STATEMENT,
    PAYMENT,
    IGNORED,
    UNMATCHED
}

data class ParsedSmsResult(
    val type: ParsedSmsType,
    val bank: BankDefinition?,
    val cardLast4: String?,
    val amountDue: Double?,
    val minimumDue: Double?,
    val currency: String = "EGP",
    val dueDate: LocalDate?,
    val paymentAmount: Double?,
    val confidence: Int, // 0..100
    val messageHash: String
)

/**
 * Pure Kotlin bilingual (Arabic + English) SMS parser for Egyptian credit card statements
 * and payment confirmations. Zero Android framework dependencies for easy unit testing.
 */
object BankSmsParser {

    private val otpKeywords = listOf(
        "otp", "one time password", "verification code", "secret code", "do not share",
        "كلمة المرور", "رمز التحقق", "كود التحقق", "الرقم السري", "كود التفعيل", "لا تشارك"
    )

    private val promoKeywords = listOf(
        "offer", "cashback up to", "win ", "discount", "installment offer", "0% interest",
        "عرض خاص", "اكسب", "خصم", "تقسيط بدون فوائد", "مسابقة"
    )

    private val paymentKeywords = listOf(
        "payment received", "payment of", "thank you for your payment", "has been credited",
        "card payment", "settled", "repayment", "paid successfully", "deposit to your credit card",
        "تم سداد", "تم تسديد", "تم استلام", "شكرا لسداد", "شكراً لسداد", "تم اضافة مبلغ",
        "تم إضافة مبلغ", "سداد بطاقتك", "سداد البطاقة", "تم الدفع", "إيداع ببطاقتك"
    )

    private val statementKeywords = listOf(
        "statement", "amount due", "total due", "total balance", "outstanding balance",
        "minimum due", "min due", "min. due", "min payment", "minimum payment",
        "due date", "due on", "payment due", "please pay", "kindly pay", "pay before",
        "on or before", "last day for payment", "grace period", "credit card bill",
        "كشف حساب", "كشف الحساب", "المبلغ المستحق", "إجمالي المبلغ", "اجمالي المبلغ",
        "رصيد كشف", "المستحق", "الحد الأدنى", "الحد الادنى", "اقل مبلغ", "أقل مبلغ",
        "تاريخ الاستحقاق", "موعد السداد", "آخر موعد", "اخر موعد", "قبل يوم", "يرجى سداد",
        "برجاء سداد", "رجاء سداد", "سداد قبل", "المبلغ المطلوب"
    )

    private val englishMonths = mapOf(
        "jan" to 1, "january" to 1,
        "feb" to 2, "february" to 2,
        "mar" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "may" to 5,
        "jun" to 6, "june" to 6,
        "jul" to 7, "july" to 7,
        "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "dec" to 12, "december" to 12
    )

    private val arabicMonths = mapOf(
        "يناير" to 1, "كانون الثاني" to 1,
        "فبراير" to 2, "شباط" to 2,
        "مارس" to 3, "آذار" to 3,
        "ابريل" to 4, "أبريل" to 4, "نيسان" to 4,
        "مايو" to 5, "أيار" to 5,
        "يونيو" to 6, "يونيه" to 6, "حزيران" to 6,
        "يوليو" to 7, "يوليه" to 7, "تموز" to 7,
        "اغسطس" to 8, "أغسطس" to 8, "آب" to 8,
        "سبتمبر" to 9, "أيلول" to 9,
        "اكتوبر" to 10, "أكتوبر" to 10, "تشرين الأول" to 10,
        "نوفمبر" to 11, "تشرين الثاني" to 11,
        "ديسمبر" to 12, "كانون الأول" to 12
    )

    private val amountPattern = """(?:\d{1,3}(?:,\d{3})+|\d+)(?:\.\d{1,2})?"""

    private val totalDueRegexes = listOf(
        // English: labeled total / statement / due amount
        Regex("""(?:total\s+(?:amount\s+)?due|statement\s+balance|total\s+balance|total\s+statement\s+amount|new\s+balance|outstanding\s+balance|amount\s+due|due\s+amount|bill\s+amount|current\s+due|total\s+due\s+amt)\s*[:\-is]*\s*(?:egp|l\.?e\.?|usd|eur|sar)?\s*($amountPattern)""", RegexOption.IGNORE_CASE),
        Regex("""($amountPattern)\s*(?:egp|l\.?e\.?|usd|eur|sar)\s*(?:is\s+)?(?:due|total\s+due)""", RegexOption.IGNORE_CASE),
        // Arabic: labeled total / due amount
        Regex("""(?:إجمالي\s+المبلغ\s+المستحق|اجمالي\s+المبلغ\s+المستحق|المبلغ\s+المستحق|إجمالي\s+المستحق|اجمالي\s+المستحق|رصيد\s+كشف\s+الحساب|إجمالي\s+الكشف|اجمالي\s+الكشف|المبلغ\s+المطلوب(?:\s+سداده)?|إجمالي\s+الرصيد|اجمالي\s+الرصيد|مستحق\s+الدفع|قيمة\s+المديونية)\s*[:\-هوم]*\s*(?:ج\.?\s*م\.?|جنيه(?:\s+مصري)?|egp|usd|sar)?\s*($amountPattern)""", RegexOption.IGNORE_CASE),
        Regex("""(?:بمبلغ|بقيمة|مبلغ|قدره)\s*[:\-]*\s*(?:ج\.?\s*م\.?|egp)?\s*($amountPattern)\s*(?:ج\.?\s*م\.?|جنيه|جم|egp|usd|sar)?""", RegexOption.IGNORE_CASE)
    )

    private val minDueRegexes = listOf(
        Regex("""(?:min(?:imum)?\.?\s*(?:amount\s+|payment\s+|amt\s+)?due|min(?:imum)?\.?\s*payment|min\.?\s*due)\s*[:\-is]*\s*(?:egp|l\.?e\.?|usd|eur|sar)?\s*($amountPattern)""", RegexOption.IGNORE_CASE),
        Regex("""(?:الحد\s+الأدنى(?:\s+للسداد|\s+المستحق|\s+للدفع)?|الحد\s+الادنى(?:\s+للسداد|\s+المستحق|\s+للدفع)?|أقل\s+مبلغ(?:\s+للسداد|\s+مستحق)?|اقل\s+مبلغ(?:\s+للسداد|\s+مستحق)?)\s*[:\-هوم]*\s*(?:ج\.?\s*م\.?|جنيه(?:\s+مصري)?|egp|usd|sar)?\s*($amountPattern)""", RegexOption.IGNORE_CASE)
    )

    private val paymentAmountRegexes = listOf(
        Regex("""(?:payment\s+of|received|credited(?:\s+with)?|amount|paid|settled)\s*[:\-]*\s*(?:egp|l\.?e\.?|usd|eur|sar)?\s*($amountPattern)""", RegexOption.IGNORE_CASE),
        Regex("""(?:سداد|تسديد|استلام|إيداع|ايداع|إضافة|اضافة|بمبلغ|مبلغ|دفعة)\s*(?:مبلغ)?\s*[:\-]*\s*(?:ج\.?\s*م\.?|egp)?\s*($amountPattern)""", RegexOption.IGNORE_CASE),
        Regex("""($amountPattern)\s*(?:egp|l\.?e\.?|ج\.?\s*م\.?|جنيه|جم|usd|sar)""", RegexOption.IGNORE_CASE)
    )

    private val cardLast4Regexes = listOf(
        Regex("""(?:ending(?:\s+with|\s+in)?|card\s+no\.?|card\s*#|credit\s+card|visa|mastercard|card)\s*[:\-#]*\s*(?:\*+|x+|X+|\.+|\s)*(\d{4})\b""", RegexOption.IGNORE_CASE),
        Regex("""(?:\*{2,}|x{2,}|X{2,})\s*(\d{4})\b"""),
        Regex("""(?:المنتهية\s+ب[ـ\-\s]*|تنتهي\s+ب[ـ\-\s]*|البطاقة\s+رقم|بطاقة\s+رقم|بطاقتك\s+رقم|الكارت\s+رقم|كارت\s+رقم|آخر\s+٤\s+أرقام|اخر\s+4\s+ارقام|رقم)\s*[:\-#*xX\s]*(\d{4})\b""", RegexOption.IGNORE_CASE)
    )

    private val dueDateAnchorRegex = Regex(
        """(?:due\s+(?:date|on|by)|payment\s+due(?:\s+date)?|on\s+or\s+before|before|last\s+day(?:\s+for\s+payment)?|pay\s+by|تاريخ\s+الاستحقاق|موعد\s+السداد|آخر\s+موعد(?:\s+للسداد)?|اخر\s+موعد(?:\s+للسداد)?|في\s+موعد\s+أقصاه|بحد\s+أقصى|بحد\s+اقصى|قبل\s+يوم|قبل\s+تاريخ|حتى\s+يوم|حتي\s+يوم|قبل)""",
        RegexOption.IGNORE_CASE
    )

    fun parse(
        sender: String,
        body: String,
        receivedDate: LocalDate = LocalDate.now(),
        customAliases: Map<String, String> = emptyMap()
    ): ParsedSmsResult {
        val normalizedBody = normalizeArabicDigits(body).replace('\u00A0', ' ').trim()
        val lower = normalizedBody.lowercase(Locale.ROOT)
        val bank = SupportedBanks.findMatchingBank(sender, normalizedBody, customAliases)
        val hash = computeHash(sender, normalizedBody)

        // Ignore OTPs immediately
        if (otpKeywords.any { lower.contains(it) }) {
            return ParsedSmsResult(
                type = ParsedSmsType.IGNORED,
                bank = bank,
                cardLast4 = null,
                amountDue = null,
                minimumDue = null,
                dueDate = null,
                paymentAmount = null,
                confidence = 0,
                messageHash = hash
            )
        }

        // Ignore pure promotional messages unless they also contain explicit due/statement numbers
        val hasStatementKeyword = statementKeywords.any { lower.contains(it) }
        val hasPaymentKeyword = paymentKeywords.any { lower.contains(it) }
        if (!hasStatementKeyword && !hasPaymentKeyword && promoKeywords.any { lower.contains(it) }) {
            return ParsedSmsResult(
                type = ParsedSmsType.IGNORED,
                bank = bank,
                cardLast4 = null,
                amountDue = null,
                minimumDue = null,
                dueDate = null,
                paymentAmount = null,
                confidence = 0,
                messageHash = hash
            )
        }

        val cardLast4 = extractCardLast4(normalizedBody)
        val currency = detectCurrency(normalizedBody)

        // Statement / due message takes precedence if both words appear (e.g., "payment due")
        val looksLikePayment = hasPaymentKeyword &&
            !lower.contains("amount due") &&
            !lower.contains("payment due") &&
            !lower.contains("total due") &&
            !lower.contains("minimum due") &&
            !lower.contains("min due") &&
            !lower.contains("تاريخ الاستحقاق") &&
            !lower.contains("المبلغ المستحق") &&
            !lower.contains("الحد الأدنى") &&
            !lower.contains("الحد الادنى")

        if (looksLikePayment) {
            val paidAmt = extractFirstAmount(normalizedBody, paymentAmountRegexes)
            val conf = (if (bank != null) 45 else 20) +
                (if (paidAmt != null) 30 else 0) +
                (if (cardLast4 != null) 25 else 0)
            return ParsedSmsResult(
                type = if (bank != null || paidAmt != null) ParsedSmsType.PAYMENT else ParsedSmsType.UNMATCHED,
                bank = bank,
                cardLast4 = cardLast4,
                amountDue = null,
                minimumDue = null,
                currency = currency,
                dueDate = null,
                paymentAmount = paidAmt,
                confidence = conf.coerceAtMost(100),
                messageHash = hash
            )
        }

        if (hasStatementKeyword) {
            val minDue = extractFirstAmount(normalizedBody, minDueRegexes)
            val totalDue = extractTotalDue(normalizedBody, minDue)
            val dueDate = extractDueDate(normalizedBody, receivedDate)

            // Reject generic credit card transaction SMS that merely say "credit card" without any bill clue
            val isActionableStatement = (totalDue != null || minDue != null || dueDate != null)
            if (isActionableStatement) {
                var confidence = 0
                if (bank != null) confidence += 25
                if (totalDue != null || minDue != null) confidence += 35
                if (dueDate != null) confidence += 30
                if (cardLast4 != null) confidence += 10
                return ParsedSmsResult(
                    type = ParsedSmsType.STATEMENT,
                    bank = bank,
                    cardLast4 = cardLast4,
                    amountDue = totalDue ?: minDue,
                    minimumDue = minDue,
                    currency = currency,
                    dueDate = dueDate,
                    paymentAmount = null,
                    confidence = confidence.coerceAtMost(100),
                    messageHash = hash
                )
            }
        }

        // Purchase or unrelated message from a known bank -> ignore quietly
        return ParsedSmsResult(
            type = if (bank != null) ParsedSmsType.IGNORED else ParsedSmsType.UNMATCHED,
            bank = bank,
            cardLast4 = cardLast4,
            amountDue = null,
            minimumDue = null,
            currency = currency,
            dueDate = null,
            paymentAmount = null,
            confidence = 0,
            messageHash = hash
        )
    }

    fun normalizeArabicDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '٠' -> sb.append('0')
                '١' -> sb.append('1')
                '٢' -> sb.append('2')
                '٣' -> sb.append('3')
                '٤' -> sb.append('4')
                '٥' -> sb.append('5')
                '٦' -> sb.append('6')
                '٧' -> sb.append('7')
                '٨' -> sb.append('8')
                '٩' -> sb.append('9')
                '۰' -> sb.append('0')
                '۱' -> sb.append('1')
                '۲' -> sb.append('2')
                '۳' -> sb.append('3')
                '۴' -> sb.append('4')
                '۵' -> sb.append('5')
                '۶' -> sb.append('6')
                '۷' -> sb.append('7')
                '۸' -> sb.append('8')
                '۹' -> sb.append('9')
                '٫' -> sb.append('.')
                '٬' -> sb.append(',')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun extractTotalDue(text: String, minDue: Double?): Double? {
        for (regex in totalDueRegexes) {
            val matches = regex.findAll(text)
            for (m in matches) {
                val value = parseAmountString(m.groupValues[1]) ?: continue
                // Skip if this exact number matched the minimum-due clause
                if (minDue != null && value == minDue) {
                    val start = (m.range.first - 20).coerceAtLeast(0)
                    val prefix = text.substring(start, m.range.first).lowercase(Locale.ROOT)
                    if (prefix.contains("min") || prefix.contains("الأدنى") || prefix.contains("الادنى") || prefix.contains("أقل") || prefix.contains("اقل")) {
                        continue
                    }
                }
                if (value >= 0.01) return value
            }
        }
        // Fallback: find the largest currency-tagged amount in the SMS
        val currencyAmountRegex = Regex(
            """(?:egp|l\.?e\.?|usd|eur|sar|ج\.?\s*م\.?|جنيه)\s*($amountPattern)|($amountPattern)\s*(?:egp|l\.?e\.?|usd|eur|sar|ج\.?\s*م\.?|جنيه|جم)""",
            RegexOption.IGNORE_CASE
        )
        val candidates = currencyAmountRegex.findAll(text).mapNotNull { m ->
            val raw = m.groupValues[1].ifBlank { m.groupValues[2] }
            parseAmountString(raw)
        }.filter { it >= 1.0 }.toList()

        return if (candidates.isNotEmpty()) {
            candidates.maxOrNull()
        } else {
            minDue
        }
    }

    private fun extractFirstAmount(text: String, regexes: List<Regex>): Double? {
        for (regex in regexes) {
            val match = regex.find(text) ?: continue
            val value = parseAmountString(match.groupValues[1])
            if (value != null && value >= 0.01) return value
        }
        return null
    }

    private fun parseAmountString(raw: String): Double? {
        val cleaned = raw.replace(",", "").trim()
        return cleaned.toDoubleOrNull()
    }

    private fun extractCardLast4(text: String): String? {
        for (regex in cardLast4Regexes) {
            val match = regex.find(text) ?: continue
            val digits = match.groupValues[1]
            // Avoid accidentally matching a calendar year (2024..2035) as last 4 digits
            if (digits.toIntOrNull() in 2020..2035 &&
                !match.value.contains("*") &&
                !match.value.contains("x", ignoreCase = true)
            ) {
                continue
            }
            return digits
        }
        return null
    }

    private fun detectCurrency(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        return when {
            lower.contains("usd") || lower.contains("دولار") -> "USD"
            lower.contains("eur") || lower.contains("يورو") -> "EUR"
            lower.contains("sar") || lower.contains("ريال") -> "SAR"
            lower.contains("aed") || lower.contains("درهم") -> "AED"
            else -> "EGP"
        }
    }

    internal fun extractDueDate(text: String, referenceDate: LocalDate): LocalDate? {
        // Prefer dates that appear after a due-date anchor phrase
        val anchorMatches = dueDateAnchorRegex.findAll(text).toList()
        for (anchor in anchorMatches) {
            val sliceStart = anchor.range.last + 1
            val sliceEnd = (sliceStart + 45).coerceAtMost(text.length)
            if (sliceStart < sliceEnd) {
                val slice = text.substring(sliceStart, sliceEnd)
                parseAnyDate(slice, referenceDate)?.let { return it }
            }
        }
        // Fallback: search the entire SMS text for any valid date
        return parseAnyDate(text, referenceDate)
    }

    private fun parseAnyDate(text: String, referenceDate: LocalDate): LocalDate? {
        // 1. yyyy-MM-dd or yyyy/MM/dd
        Regex("""\b(20\d{2})[/\-.](\d{1,2})[/\-.](\d{1,2})\b""").find(text)?.let { m ->
            val y = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            val d = m.groupValues[3].toInt()
            safeDate(y, mo, d)?.let { return it }
        }

        // 2. dd/MM/yyyy or dd-MM-yyyy or dd/MM/yy
        Regex("""\b(\d{1,2})[/\-.](\d{1,2})[/\-.](\d{2,4})\b""").find(text)?.let { m ->
            val d = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            val yRaw = m.groupValues[3].toInt()
            val y = if (yRaw < 100) 2000 + yRaw else yRaw
            safeDate(y, mo, d)?.let { return it }
        }

        // 3. dd MMM yyyy or dd MMM (English)
        Regex("""\b(\d{1,2})\s+([A-Za-z]{3,9})(?:[,\s]+(20\d{2}))?\b""").find(text)?.let { m ->
            val d = m.groupValues[1].toInt()
            val monthStr = m.groupValues[2].lowercase(Locale.ROOT)
            val mo = englishMonths[monthStr]
            if (mo != null) {
                val y = m.groupValues[3].toIntOrNull() ?: inferYear(mo, d, referenceDate)
                safeDate(y, mo, d)?.let { return it }
            }
        }

        // 4. MMM dd, yyyy (English)
        Regex("""\b([A-Za-z]{3,9})\s+(\d{1,2})(?:[,\s]+(20\d{2}))?\b""").find(text)?.let { m ->
            val monthStr = m.groupValues[1].lowercase(Locale.ROOT)
            val mo = englishMonths[monthStr]
            val d = m.groupValues[2].toInt()
            if (mo != null) {
                val y = m.groupValues[3].toIntOrNull() ?: inferYear(mo, d, referenceDate)
                safeDate(y, mo, d)?.let { return it }
            }
        }

        // 5. Arabic month names: e.g. "25 يناير 2027" or "25 يناير"
        val arabicMonthPattern = arabicMonths.keys.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
        Regex("""\b(\d{1,2})\s+($arabicMonthPattern)(?:\s+(20\d{2}))?""").find(text)?.let { m ->
            val d = m.groupValues[1].toInt()
            val mo = arabicMonths[m.groupValues[2]]
            if (mo != null) {
                val y = m.groupValues[3].toIntOrNull() ?: inferYear(mo, d, referenceDate)
                safeDate(y, mo, d)?.let { return it }
            }
        }

        // 6. dd/MM without year (common in short SMS)
        Regex("""\b(\d{1,2})/(\d{1,2})\b""").find(text)?.let { m ->
            val d = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            if (mo in 1..12 && d in 1..31) {
                val y = inferYear(mo, d, referenceDate)
                safeDate(y, mo, d)?.let { return it }
            }
        }

        return null
    }

    private fun inferYear(month: Int, day: Int, ref: LocalDate): Int {
        val candidate = safeDate(ref.year, month, day) ?: return ref.year
        // If the date appears more than 45 days in the past, it likely refers to next year (e.g. Dec -> Jan)
        return if (candidate.isBefore(ref.minusDays(45))) ref.year + 1 else ref.year
    }

    private fun safeDate(year: Int, month: Int, day: Int): LocalDate? {
        if (month !in 1..12 || year !in 2020..2040) return null
        val maxDay = YearMonth.of(year, month).lengthOfMonth()
        if (day !in 1..maxDay) return null
        return LocalDate.of(year, month, day)
    }

    fun computeHash(sender: String, body: String): String {
        val input = "${sender.trim().uppercase()}|${body.trim().replace(Regex("\\s+"), " ")}"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}
