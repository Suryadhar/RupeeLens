package com.rupeelens.tracker.parser

import com.rupeelens.tracker.data.model.ExpenseCategory
import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.data.model.IngestionChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseParsersTest {

    private val now = 1798000000000L

    @Test
    fun parsesPhonePePaidSms() {
        val sms = "Paid Rs.450.00 to SWIGGY via PhonePe UPI from A/C XX1234. UPI Ref 412345678901."
        val parsed = SmsExpenseParser.parse("VK-PHONPE", sms, now)
        assertNotNull(parsed)
        parsed!!
        assertEquals(45000L, parsed.amountPaise)
        assertEquals(ExpenseSource.PHONEPE_UPI, parsed.source)
        assertEquals(ExpenseCategory.FOOD, parsed.category)
        assertTrue(parsed.merchant.contains("Swiggy", ignoreCase = true))
        assertEquals("412345678901", parsed.referenceId)
        assertEquals("1234", parsed.accountLast4)
        assertFalse(parsed.isRefundOrCredit)
    }

    @Test
    fun parsesBankUpiVpaSmsWithPhonePeHandle() {
        val sms = "Rs.200.00 debited from A/c XX3456 on 20-12-26 to VPA chaiwala@ybl (UPI Ref No 987654321098). Not you? Call 1800..."
        val parsed = SmsExpenseParser.parse("AD-AXISBK", sms, now)
        assertNotNull(parsed)
        parsed!!
        assertEquals(20000L, parsed.amountPaise)
        assertEquals(ExpenseSource.PHONEPE_UPI, parsed.source)
        assertEquals("987654321098", parsed.referenceId)
        assertFalse(parsed.isRefundOrCredit)
    }

    @Test
    fun parsesIciciCreditCardSmsAndIgnoresAvlLimit() {
        val sms = "ICICI Bank Credit Card XX4012 debited for INR 2,499.00 on 18-Dec-26. Info: AMAZON RETAIL. Avl Lmt: INR 1,45,000.00."
        val parsed = SmsExpenseParser.parse("JD-ICICIB", sms, now)
        assertNotNull(parsed)
        parsed!!
        assertEquals(249900L, parsed.amountPaise)
        assertEquals(ExpenseSource.ICICI_CARD, parsed.source)
        assertEquals(ExpenseCategory.SHOPPING, parsed.category)
        assertEquals("4012", parsed.accountLast4)
        assertTrue(parsed.merchant.contains("Amazon", ignoreCase = true))
        assertFalse(parsed.isRefundOrCredit)
    }

    @Test
    fun parsesIciciUpiDebitWithCreditedMerchantTextAsExpenseNotRefund() {
        val sms = "Dear Customer, Acct XX5678 is debited with Rs 320.00 on 15-Dec-26; Uber India credited. UPI:423456789012. -ICICI Bank"
        val parsed = SmsExpenseParser.parse("AX-ICICIB", sms, now)
        assertNotNull(parsed)
        parsed!!
        assertEquals(32000L, parsed.amountPaise)
        assertEquals(ExpenseCategory.TRAVEL, parsed.category)
        assertTrue(parsed.merchant.contains("Uber", ignoreCase = true))
        assertFalse(parsed.isRefundOrCredit)
        assertEquals("423456789012", parsed.referenceId)
    }

    @Test
    fun parsesAxisCreditCardSms() {
        val sms = "INR 1,850.50 spent on Axis Bank Card no. XX9012 on 19-12-2026 18:45:12 at BIGBASKET. Avl lmt: INR 82,450.00."
        val parsed = SmsExpenseParser.parse("VM-AXISBK", sms, now)
        assertNotNull(parsed)
        parsed!!
        assertEquals(185050L, parsed.amountPaise)
        assertEquals(ExpenseSource.AXIS_CARD, parsed.source)
        assertEquals(ExpenseCategory.GROCERIES, parsed.category)
        assertEquals("9012", parsed.accountLast4)
        assertTrue(parsed.merchant.contains("Bigbasket", ignoreCase = true))
        assertFalse(parsed.isRefundOrCredit)
    }

    @Test
    fun parsesIciciCreditCardGmailHtmlAlert() {
        val html = """
            <html><body>
            <p>Dear Cardmember,</p>
            <p>Your ICICI Bank Credit Card ending 4012 has been used for a transaction of <b>INR 1,299.00</b> on Dec 19, 2026 at BOOKMYSHOW.</p>
            <p>Available Credit Limit: INR 1,20,000.00</p>
            </body></html>
        """.trimIndent()
        val parsed = GmailEmailParser.parse(
            fromHeader = "credit_cards@icicibank.com",
            subject = "Transaction alert for your ICICI Bank Credit Card",
            rawBody = html,
            receivedMillis = now
        )
        assertNotNull(parsed)
        parsed!!
        assertEquals(129900L, parsed.amountPaise)
        assertEquals(ExpenseSource.ICICI_CARD, parsed.source)
        assertEquals(IngestionChannel.GMAIL, parsed.channel)
        assertEquals(ExpenseCategory.ENTERTAINMENT, parsed.category)
        assertEquals("4012", parsed.accountLast4)
    }

    @Test
    fun parsesAxisCreditCardGmailAlert() {
        val body = "Dear Customer, Thank you for using your Axis Bank Credit Card ending with 8845 for a transaction of INR 3,299.00 at FLIPKART on 21-12-2026."
        val parsed = GmailEmailParser.parse(
            fromHeader = "alerts@axisbank.com",
            subject = "Transaction alert on Axis Bank Credit Card",
            rawBody = body,
            receivedMillis = now
        )
        assertNotNull(parsed)
        parsed!!
        assertEquals(329900L, parsed.amountPaise)
        assertEquals(ExpenseSource.AXIS_CARD, parsed.source)
        assertEquals(ExpenseCategory.SHOPPING, parsed.category)
        assertEquals("8845", parsed.accountLast4)
    }

    @Test
    fun ignoresOtpAndStatementAndBillPayment() {
        val otp = "Your OTP for ICICI Bank Credit Card transaction of INR 4,500.00 is 839201. Do not share."
        assertNull(SmsExpenseParser.parse("ICICIB", otp, now))

        val billReminder = "Your Axis Bank Credit Card statement is generated. Total Amount Due: INR 14,500.00 due on 05-Jan-27."
        assertNull(SmsExpenseParser.parse("AXISBK", billReminder, now))

        val ccPayment = "Thank you for the payment towards your ICICI Bank Credit Card XX4012 of INR 14,500.00."
        assertNull(SmsExpenseParser.parse("ICICIB", ccPayment, now))

        val failed = "Transaction of Rs.500.00 to ZOMATO via PhonePe UPI has failed due to insufficient balance."
        assertNull(SmsExpenseParser.parse("PHONPE", failed, now))

        val emailStmt = GmailEmailParser.parse(
            fromHeader = "estatement@icicibank.com",
            subject = "Your ICICI Bank Credit Card Statement for Dec 2026",
            rawBody = "Total amount due INR 18,400.00",
            receivedMillis = now
        )
        assertNull(emailStmt)
    }

    @Test
    fun deduplicatesSmsAndGmailWithSameReferenceOrDetails() {
        val sms = SmsExpenseParser.parse(
            "ICICIB",
            "ICICI Bank Credit Card XX4012 debited for INR 2,499.00 on 18-Dec-26. Info: AMAZON RETAIL. Ref 998877665544.",
            now
        )!!
        val email = GmailEmailParser.parse(
            "alerts@icicibank.com",
            "ICICI Bank Credit Card Alert",
            "Your ICICI Bank Credit Card XX4012 was used for INR 2,499.00 at AMAZON RETAIL on 18-Dec-26. Ref No: 998877665544.",
            now
        )!!
        assertEquals(sms.sourceFingerprint, email.sourceFingerprint)
    }

    @Test
    fun parsesBankUpiGmailAlertEmail() {
        val body = "Dear Customer, Rs.640.00 has been debited from account **1234 to VPA apollopharmacy@ybl on 21-12-26. Your UPI transaction reference number is 512345678901."
        val parsed = GmailEmailParser.parse(
            fromHeader = "alerts@hdfcbank.net",
            subject = "View: Account update for your HDFC Bank A/c",
            rawBody = body,
            receivedMillis = now
        )
        assertNotNull(parsed)
        parsed!!
        assertEquals(64000L, parsed.amountPaise)
        assertEquals(ExpenseSource.PHONEPE_UPI, parsed.source)
        assertEquals(ExpenseCategory.HEALTH, parsed.category)
        assertEquals("512345678901", parsed.referenceId)
    }

    @Test
    fun importsPhonePeAndBankCsvStatements() {
        val csv = """
            Date,Merchant,Source,Type,Amount,Reference ID
            2026-12-20,"Swiggy",PhonePe UPI,Debit,485.50,UTR11223344
            2026-12-21,"Amazon Retail",ICICI Credit Card,Debit,2499.00,ICICI998877
            2026-12-22,"Myntra",Axis Credit Card,Refund,499.00,AXIS554433
        """.trimIndent()
        val result = com.rupeelens.tracker.data.export.CsvStatementImporter.parseCsvContent(csv)
        assertEquals(3, result.scannedRows)
        assertEquals(3, result.items.size)
        assertEquals(ExpenseSource.PHONEPE_UPI, result.items[0].source)
        assertEquals(48550L, result.items[0].amountPaise)
        assertEquals(ExpenseCategory.FOOD, result.items[0].category)
        assertEquals(ExpenseSource.ICICI_CARD, result.items[1].source)
        assertEquals(ExpenseSource.AXIS_CARD, result.items[2].source)
        assertTrue(result.items[2].isRefundOrCredit)
    }

    @Test
    fun formatsIndianCurrencyProperly() {
        assertEquals("₹1,24,580", CurrencyFormatter.formatPaise(12458000L))
        assertEquals("₹1,24,580.50", CurrencyFormatter.formatExactPaise(12458050L))
        assertEquals("₹24.9k", CurrencyFormatter.formatCompact(2485000L))
        assertEquals("₹1.5L", CurrencyFormatter.formatCompact(15000000L))
        assertEquals(249950L, CurrencyFormatter.parseRupeesToPaise("₹2,499.50"))
    }
}
