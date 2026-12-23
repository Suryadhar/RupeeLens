package com.rupeelens.tracker.parser

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object CurrencyFormatter {
    private fun formatIndianNumber(wholeRupees: Long, paisePart: Int? = null): String {
        val digits = wholeRupees.toString()
        val grouped = if (digits.length <= 3) {
            digits
        } else {
            val lastThree = digits.takeLast(3)
            val rest = digits.dropLast(3)
            val pairs = rest.reversed().chunked(2).joinToString(",").reversed()
            "$pairs,$lastThree"
        }
        return if (paisePart != null) {
            "$grouped.${paisePart.toString().padStart(2, '0')}"
        } else {
            grouped
        }
    }

    fun formatPaise(paise: Long, showDecimals: Boolean = false, includeSign: Boolean = false): String {
        val isNegative = paise < 0
        val absPaise = abs(paise)
        val formatted = if (showDecimals) {
            formatIndianNumber(absPaise / 100L, (absPaise % 100L).toInt())
        } else {
            val rounded = (absPaise / 100.0).roundToLong()
            formatIndianNumber(rounded)
        }
        val prefix = when {
            isNegative -> "-₹"
            includeSign -> "+₹"
            else -> "₹"
        }
        return "$prefix$formatted"
    }

    fun formatExactPaise(paise: Long): String {
        val isNegative = paise < 0
        val absPaise = abs(paise)
        val hasPaise = absPaise % 100L != 0L
        val num = if (hasPaise) {
            formatIndianNumber(absPaise / 100L, (absPaise % 100L).toInt())
        } else {
            formatIndianNumber(absPaise / 100L)
        }
        return if (isNegative) "-₹$num" else "₹$num"
    }

    fun formatCompact(paise: Long): String {
        val rupees = abs(paise) / 100.0
        val sign = if (paise < 0) "-" else ""
        return when {
            rupees >= 100_000.0 -> "${sign}₹${String.format(Locale.US, "%.1fL", rupees / 100_000.0)}"
            rupees >= 1_000.0 -> "${sign}₹${String.format(Locale.US, "%.1fk", rupees / 1_000.0)}"
            else -> "${sign}₹${rupees.roundToLong()}"
        }
    }

    fun parseRupeesToPaise(input: String): Long? {
        val cleaned = input
            .replace("₹", "")
            .replace("INR", "", ignoreCase = true)
            .replace("Rs.", "", ignoreCase = true)
            .replace("Rs", "", ignoreCase = true)
            .replace(",", "")
            .trim()
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value <= 0.0 || value.isNaN() || value.isInfinite()) return null
        return (value * 100.0).roundToLong()
    }
}

object DateUtils {
    val indiaZone: ZoneId = ZoneId.of("Asia/Kolkata")
    private val monthKeyFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)
    private val monthDisplayFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
    private val monthShortFormatter = DateTimeFormatter.ofPattern("MMM yy", Locale.US)
    private val monthOnlyFormatter = DateTimeFormatter.ofPattern("MMM", Locale.US)
    private val dateDisplayFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)
    private val dateShortFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.US)
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.US)

    fun currentMonthKey(zoneId: ZoneId = indiaZone): String =
        YearMonth.now(zoneId).format(monthKeyFormatter)

    fun monthKeyFor(timestampMillis: Long, zoneId: ZoneId = indiaZone): String =
        Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDate().format(monthKeyFormatter)

    fun formatMonthDisplay(monthKey: String): String {
        val ym = runCatching { YearMonth.parse(monthKey, monthKeyFormatter) }.getOrNull() ?: return monthKey
        return ym.format(monthDisplayFormatter)
    }

    fun formatMonthShort(monthKey: String): String {
        val ym = runCatching { YearMonth.parse(monthKey, monthKeyFormatter) }.getOrNull() ?: return monthKey
        return ym.format(monthShortFormatter)
    }

    fun formatMonthOnly(monthKey: String): String {
        val ym = runCatching { YearMonth.parse(monthKey, monthKeyFormatter) }.getOrNull() ?: return monthKey
        return ym.format(monthOnlyFormatter)
    }

    fun shiftMonth(monthKey: String, deltaMonths: Long): String {
        val ym = runCatching { YearMonth.parse(monthKey, monthKeyFormatter) }.getOrDefault(YearMonth.now(indiaZone))
        return ym.plusMonths(deltaMonths).format(monthKeyFormatter)
    }

    fun localDateFor(timestampMillis: Long, zoneId: ZoneId = indiaZone): LocalDate =
        Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDate()

    fun formatDateGroupHeader(timestampMillis: Long, zoneId: ZoneId = indiaZone): String {
        val date = localDateFor(timestampMillis, zoneId)
        val today = LocalDate.now(zoneId)
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(dateDisplayFormatter)
        }
    }

    fun formatTime(timestampMillis: Long, zoneId: ZoneId = indiaZone): String =
        Instant.ofEpochMilli(timestampMillis).atZone(zoneId).format(timeFormatter)

    fun formatDateShort(timestampMillis: Long, zoneId: ZoneId = indiaZone): String =
        Instant.ofEpochMilli(timestampMillis).atZone(zoneId).format(dateShortFormatter)

    fun formatDateTime(timestampMillis: Long, zoneId: ZoneId = indiaZone): String =
        Instant.ofEpochMilli(timestampMillis).atZone(zoneId).format(dateTimeFormatter)

    fun startOfTodayMillis(zoneId: ZoneId = indiaZone): Long =
        LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun startOfDayMillis(date: LocalDate, zoneId: ZoneId = indiaZone): Long =
        date.atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun isSameDay(aMillis: Long, bMillis: Long, zoneId: ZoneId = indiaZone): Boolean =
        localDateFor(aMillis, zoneId) == localDateFor(bMillis, zoneId)
}
