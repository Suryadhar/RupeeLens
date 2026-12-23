package com.rupeelens.tracker.data

import com.rupeelens.tracker.data.db.ExpenseEntity
import com.rupeelens.tracker.data.model.ExpenseCategory
import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.data.model.IngestionChannel
import com.rupeelens.tracker.parser.DateUtils
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

object SampleDataSeeder {
    private data class SeedSpec(
        val daysAgo: Long,
        val hour: Int,
        val minute: Int,
        val amountRupees: Double,
        val merchant: String,
        val category: ExpenseCategory,
        val source: ExpenseSource,
        val channel: IngestionChannel,
        val last4: String?,
        val ref: String,
        val isRefund: Boolean = false
    )

    fun buildRealisticDemoExpenses(): List<ExpenseEntity> {
        val today = LocalDate.now(DateUtils.indiaZone)
        val specs = listOf(
            // Current month / recent days
            SeedSpec(0, 13, 15, 485.0, "Swiggy", ExpenseCategory.FOOD, ExpenseSource.PHONEPE_UPI, IngestionChannel.SMS, null, "DEMO-UPI-1001"),
            SeedSpec(0, 9, 40, 220.0, "Uber India", ExpenseCategory.TRAVEL, ExpenseSource.PHONEPE_UPI, IngestionChannel.SMS, null, "DEMO-UPI-1002"),
            SeedSpec(1, 20, 10, 2499.0, "Amazon Retail", ExpenseCategory.SHOPPING, ExpenseSource.ICICI_CARD, IngestionChannel.GMAIL, "4012", "DEMO-ICICI-2001"),
            SeedSpec(1, 18, 5, 1140.0, "Blinkit", ExpenseCategory.GROCERIES, ExpenseSource.PHONEPE_UPI, IngestionChannel.SMS, null, "DEMO-UPI-1003"),
            SeedSpec(2, 21, 30, 1850.0, "BigBasket", ExpenseCategory.GROCERIES, ExpenseSource.AXIS_CARD, IngestionChannel.GMAIL, "8845", "DEMO-AXIS-3001"),
            SeedSpec(2, 16, 0, 340.0, "Third Wave Coffee", ExpenseCategory.FOOD, ExpenseSource.PHONEPE_UPI, IngestionChannel.NOTIFICATION, null, "DEMO-UPI-1004"),
            SeedSpec(3, 19, 45, 799.0, "BookMyShow", ExpenseCategory.ENTERTAINMENT, ExpenseSource.ICICI_CARD, IngestionChannel.GMAIL, "4012", "DEMO-ICICI-2002"),
            SeedSpec(4, 11, 20, 3299.0, "Flipkart", ExpenseCategory.SHOPPING, ExpenseSource.AXIS_CARD, IngestionChannel.GMAIL, "8845", "DEMO-AXIS-3002"),
            SeedSpec(5, 8, 55, 650.0, "Zepto", ExpenseCategory.GROCERIES, ExpenseSource.PHONEPE_UPI, IngestionChannel.SMS, null, "DEMO-UPI-1005"),
            SeedSpec(6, 14, 10, 1950.0, "Shell Fuel Station", ExpenseCategory.TRAVEL, ExpenseSource.ICICI_CARD, IngestionChannel.GMAIL, "4012", "DEMO-ICICI-2003"),
            SeedSpec(7, 10, 30, 999.0, "ACT Fibernet", ExpenseCategory.BILLS, ExpenseSource.AXIS_CARD, IngestionChannel.GMAIL, "8845", "DEMO-AXIS-3003"),
            SeedSpec(8, 20, 0, 1280.0, "Zomato", ExpenseCategory.FOOD, ExpenseSource.ICICI_CARD, IngestionChannel.GMAIL, "4012", "DEMO-ICICI-2004"),
            SeedSpec(9, 12, 15, 640.0, "Apollo Pharmacy", ExpenseCategory.HEALTH, ExpenseSource.PHONEPE_UPI, IngestionChannel.SMS, null, "DEMO-UPI-1006"),
            SeedSpec(10, 17, 45, 1500.0, "Rahul Sharma", ExpenseCategory.TRANSFERS, ExpenseSource.PHONEPE_UPI, IngestionChannel.SMS, null, "DEMO-UPI-1007"),
            SeedSpec(12, 9, 15, 719.0, "Airtel Postpaid", ExpenseCategory.BILLS, ExpenseSource.AXIS_CARD, IngestionChannel.GMAIL, "8845", "DEMO-AXIS-3004"),
            SeedSpec(13, 21, 5, 649.0, "Netflix India", ExpenseCategory.ENTERTAINMENT, ExpenseSource.ICICI_CARD, IngestionChannel.GMAIL, "4012", "DEMO-ICICI-2005"),
            SeedSpec(14, 15, 30, 4200.0, "IndiGo Airlines", ExpenseCategory.TRAVEL, ExpenseSource.ICICI_CARD, IngestionChannel.GMAIL, "4012", "DEMO-ICICI-2006"),
            SeedSpec(16, 19, 10, 499.0, "Myntra Refund", ExpenseCategory.SHOPPING, ExpenseSource.AXIS_CARD, IngestionChannel.GMAIL, "8845", "DEMO-AXIS-3005", isRefund = true),
            // Prior month comparison data
            SeedSpec(34, 18, 0, 3850.0, "Amazon India", ExpenseCategory.SHOPPING, ExpenseSource.ICICI_CARD, IngestionChannel.GMAIL, "4012", "DEMO-ICICI-2010"),
            SeedSpec(37, 13, 0, 2140.0, "DMart", ExpenseCategory.GROCERIES, ExpenseSource.PHONEPE_UPI, IngestionChannel.SMS, null, "DEMO-UPI-1010"),
            SeedSpec(40, 20, 30, 1690.0, "Zomato Dining", ExpenseCategory.FOOD, ExpenseSource.AXIS_CARD, IngestionChannel.GMAIL, "8845", "DEMO-AXIS-3010"),
            SeedSpec(43, 11, 45, 2950.0, "MakeMyTrip", ExpenseCategory.TRAVEL, ExpenseSource.ICICI_CARD, IngestionChannel.GMAIL, "4012", "DEMO-ICICI-2011"),
            SeedSpec(48, 16, 15, 1850.0, "BESCOM Electricity", ExpenseCategory.BILLS, ExpenseSource.PHONEPE_UPI, IngestionChannel.SMS, null, "DEMO-UPI-1011"),
            SeedSpec(65, 19, 0, 5400.0, "Croma Retail", ExpenseCategory.SHOPPING, ExpenseSource.ICICI_CARD, IngestionChannel.GMAIL, "4012", "DEMO-ICICI-2012"),
            SeedSpec(68, 14, 20, 3200.0, "BigBasket", ExpenseCategory.GROCERIES, ExpenseSource.AXIS_CARD, IngestionChannel.GMAIL, "8845", "DEMO-AXIS-3012"),
            SeedSpec(71, 10, 0, 2100.0, "PhonePe UPI Transfer", ExpenseCategory.TRANSFERS, ExpenseSource.PHONEPE_UPI, IngestionChannel.SMS, null, "DEMO-UPI-1012"),
            SeedSpec(95, 17, 10, 4100.0, "Flipkart", ExpenseCategory.SHOPPING, ExpenseSource.AXIS_CARD, IngestionChannel.GMAIL, "8845", "DEMO-AXIS-3013"),
            SeedSpec(100, 12, 30, 2600.0, "Swiggy Instamart", ExpenseCategory.GROCERIES, ExpenseSource.PHONEPE_UPI, IngestionChannel.SMS, null, "DEMO-UPI-1013")
        )

        return specs.map { spec ->
            val date = today.minusDays(spec.daysAgo)
            val ts = ZonedDateTime.of(date, LocalTime.of(spec.hour, spec.minute), DateUtils.indiaZone)
                .toInstant().toEpochMilli()
            ExpenseEntity(
                amountPaise = (spec.amountRupees * 100).toLong(),
                merchant = spec.merchant,
                category = spec.category.name,
                source = spec.source.name,
                channel = IngestionChannel.DEMO.name,
                accountLast4 = spec.last4,
                referenceId = spec.ref,
                rawSnippet = "Sample ${spec.source.displayName} alert (${spec.channel.displayName})",
                timestampMillis = ts,
                isRefundOrCredit = spec.isRefund,
                monthKey = DateUtils.monthKeyFor(ts),
                notes = "Sample entry — delete anytime from Settings",
                sourceFingerprint = "DEMO_${spec.ref}"
            )
        }
    }
}
