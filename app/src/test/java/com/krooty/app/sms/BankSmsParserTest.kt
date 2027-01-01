package com.krooty.app.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class BankSmsParserTest {

    @Test
    fun parsesAbkEnglishStatement() {
        val result = BankSmsParser.parse(
            sender = "ABK-Egypt",
            body = "Dear Customer, your ABK credit card ending with 4582 statement balance is EGP 8,450.75. Min due EGP 422.50. Payment due date is 25/01/2027.",
            receivedDate = LocalDate.of(2027, 1, 2)
        )
        assertEquals(ParsedSmsType.STATEMENT, result.type)
        assertEquals("abk", result.bank?.id)
        assertEquals("4582", result.cardLast4)
        assertEquals(8450.75, result.amountDue!!, 0.01)
        assertEquals(422.50, result.minimumDue!!, 0.01)
        assertEquals("EGP", result.currency)
        assertEquals(LocalDate.of(2027, 1, 25), result.dueDate)
    }

    @Test
    fun parsesHdbArabicStatementWithIndicDigits() {
        val result = BankSmsParser.parse(
            sender = "HDB",
            body = "عميلنا العزيز، تم إصدار كشف حساب بطاقة الائتمان المنتهية بـ ٧٧١٤ بمبلغ مستحق ٥,٢٠٠٫٥٠ ج.م والحد الأدنى ٢٦٠٫٠٠ ج.م وتاريخ الاستحقاق ٢٠ يناير ٢٠٢٧.",
            receivedDate = LocalDate.of(2027, 1, 1)
        )
        assertEquals(ParsedSmsType.STATEMENT, result.type)
        assertEquals("hdb", result.bank?.id)
        assertEquals("7714", result.cardLast4)
        assertEquals(5200.50, result.amountDue!!, 0.01)
        assertEquals(260.0, result.minimumDue!!, 0.01)
        assertEquals(LocalDate.of(2027, 1, 20), result.dueDate)
    }

    @Test
    fun parsesBdcStatementWithMaskedCard() {
        val result = BankSmsParser.parse(
            sender = "BDC",
            body = "Banque du Caire: Credit Card ****3309 total amount due EGP 12,780.50, min payment EGP 639.00 due on 15 Feb 2027.",
            receivedDate = LocalDate.of(2027, 1, 22)
        )
        assertEquals(ParsedSmsType.STATEMENT, result.type)
        assertEquals("bdc", result.bank?.id)
        assertEquals("3309", result.cardLast4)
        assertEquals(12780.50, result.amountDue!!, 0.01)
        assertEquals(639.0, result.minimumDue!!, 0.01)
        assertEquals(LocalDate.of(2027, 2, 15), result.dueDate)
    }

    @Test
    fun parsesCreditAgricoleStatement() {
        val result = BankSmsParser.parse(
            sender = "CAE",
            body = "Credit Agricole: Your card ending 9021 statement is issued. Total due: EGP 3,900.00. Minimum due: EGP 195.00. Pay before 28/01/27.",
            receivedDate = LocalDate.of(2027, 1, 5)
        )
        assertEquals(ParsedSmsType.STATEMENT, result.type)
        assertEquals("cae", result.bank?.id)
        assertEquals("9021", result.cardLast4)
        assertEquals(3900.0, result.amountDue!!, 0.01)
        assertEquals(195.0, result.minimumDue!!, 0.01)
        assertEquals(LocalDate.of(2027, 1, 28), result.dueDate)
    }

    @Test
    fun parsesBankNxtArabicStatement() {
        val result = BankSmsParser.parse(
            sender = "BankNXT",
            body = "بنك نكست: إجمالي المبلغ المستحق لبطاقتك رقم 6140 هو 6,150.00 ج.م، الحد الأدنى للسداد 307.50 ج.م، آخر موعد للسداد 18/01/2027.",
            receivedDate = LocalDate.of(2027, 1, 1)
        )
        assertEquals(ParsedSmsType.STATEMENT, result.type)
        assertEquals("nxt", result.bank?.id)
        assertEquals("6140", result.cardLast4)
        assertEquals(6150.0, result.amountDue!!, 0.01)
        assertEquals(307.50, result.minimumDue!!, 0.01)
        assertEquals(LocalDate.of(2027, 1, 18), result.dueDate)
    }

    @Test
    fun handlesYearRolloverForShortDate() {
        val result = BankSmsParser.parse(
            sender = "ABK",
            body = "ABK credit card ending 1122 total due EGP 4,000 due before 05/01.",
            receivedDate = LocalDate.of(2026, 12, 20)
        )
        assertEquals(ParsedSmsType.STATEMENT, result.type)
        assertEquals(LocalDate.of(2027, 1, 5), result.dueDate)
    }

    @Test
    fun parsesArabicPaymentConfirmation() {
        val result = BankSmsParser.parse(
            sender = "BDC",
            body = "تم سداد مبلغ 12,780.50 ج.م في بطاقتك المنتهية بـ 3309 بنجاح.",
            receivedDate = LocalDate.of(2027, 1, 20)
        )
        assertEquals(ParsedSmsType.PAYMENT, result.type)
        assertEquals("bdc", result.bank?.id)
        assertEquals("3309", result.cardLast4)
        assertEquals(12780.50, result.paymentAmount!!, 0.01)
    }

    @Test
    fun parsesEnglishPaymentConfirmation() {
        val result = BankSmsParser.parse(
            sender = "CAE",
            body = "Thank you for your payment of EGP 3,900.00 to your credit card ending 9021.",
            receivedDate = LocalDate.of(2027, 1, 18)
        )
        assertEquals(ParsedSmsType.PAYMENT, result.type)
        assertEquals("cae", result.bank?.id)
        assertEquals(3900.0, result.paymentAmount!!, 0.01)
    }

    @Test
    fun ignoresOtpMessages() {
        val result = BankSmsParser.parse(
            sender = "ABK",
            body = "Your OTP verification code is 482910. Do not share it with anyone.",
            receivedDate = LocalDate.of(2027, 1, 1)
        )
        assertEquals(ParsedSmsType.IGNORED, result.type)
        assertNull(result.amountDue)
    }

    @Test
    fun supportsCustomSenderAlias() {
        val result = BankSmsParser.parse(
            sender = "MYBANK-MSG",
            body = "Credit card ending 5544 amount due EGP 2,500.00 due date 30/01/2027.",
            receivedDate = LocalDate.of(2027, 1, 5),
            customAliases = mapOf("MYBANK-MSG" to "hdb")
        )
        assertEquals(ParsedSmsType.STATEMENT, result.type)
        assertNotNull(result.bank)
        assertEquals("hdb", result.bank?.id)
        assertEquals(2500.0, result.amountDue!!, 0.01)
    }

    @Test
    fun parsesAdcbFromSender8159English() {
        val result = BankSmsParser.parse(
            sender = "8159",
            body = "Your credit card ending with 5520 total amount due EGP 4,320.00, min due EGP 216.00. Due date is 25/01/2027.",
            receivedDate = LocalDate.of(2027, 1, 2)
        )
        assertEquals(ParsedSmsType.STATEMENT, result.type)
        assertEquals("adcb", result.bank?.id)
        assertEquals("5520", result.cardLast4)
        assertEquals(4320.0, result.amountDue!!, 0.01)
        assertEquals(216.0, result.minimumDue!!, 0.01)
        assertEquals(LocalDate.of(2027, 1, 25), result.dueDate)
    }

    @Test
    fun parsesAdcbFromSender8159Arabic() {
        val result = BankSmsParser.parse(
            sender = "8159",
            body = "تم إصدار كشف حساب بطاقتك المنتهية بـ 1234 بمبلغ مستحق 3,100.00 ج.م والحد الأدنى 155.00 ج.م وتاريخ الاستحقاق 22/01/2027.",
            receivedDate = LocalDate.of(2027, 1, 1)
        )
        assertEquals(ParsedSmsType.STATEMENT, result.type)
        assertEquals("adcb", result.bank?.id)
        assertEquals("1234", result.cardLast4)
        assertEquals(3100.0, result.amountDue!!, 0.01)
        assertEquals(155.0, result.minimumDue!!, 0.01)
        assertEquals(LocalDate.of(2027, 1, 22), result.dueDate)
    }

    @Test
    fun doesNotMisidentifyCardEnding8159AsAdcb() {
        val result = BankSmsParser.parse(
            sender = "CIB",
            body = "Your credit card ending with 8159 total amount due EGP 2,000.00 due date 25/01/2027.",
            receivedDate = LocalDate.of(2027, 1, 2)
        )
        assertEquals("cib", result.bank?.id)
        assertEquals("8159", result.cardLast4)
    }

    @Test
    fun resolvesMonthStartAsDayOne() {
        val start = SmsInboxScanner.resolveScanStartDate(
            fromMonthStart = true,
            customStartDay = 1,
            today = LocalDate.of(2027, 1, 18)
        )
        assertEquals(LocalDate.of(2027, 1, 1), start)
    }
}
