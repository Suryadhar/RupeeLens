package com.rupeelens.tracker.data.export

import android.content.Context
import android.net.Uri
import com.rupeelens.tracker.data.ExpenseRepository
import com.rupeelens.tracker.data.model.ExpenseCategory
import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.data.model.IngestionChannel
import com.rupeelens.tracker.data.model.ParsedExpense
import com.rupeelens.tracker.data.model.SyncResult
import com.rupeelens.tracker.parser.CurrencyFormatter
import com.rupeelens.tracker.parser.DateUtils
import com.rupeelens.tracker.parser.MerchantCategorizer
import com.rupeelens.tracker.parser.ParserHelpers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale

object CsvStatementImporter {

    private val dateFormats = listOf(
        "yyyy-MM-dd",
        "dd-MM-yyyy",
        "dd/MM/yyyy",
        "dd-MM-yy",
        "dd/MM/yy",
        "dd MMM yyyy",
        "dd-MMM-yyyy",
        "dd-MMM-yy",
        "MMM dd, yyyy"
    ).map {
        DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(it).toFormatter(Locale.ENGLISH)
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        repository: ExpenseRepository
    ): SyncResult = withContext(Dispatchers.IO) {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            }.orEmpty()
        }.getOrElse { err ->
            return@withContext SyncResult(
                IngestionChannel.MANUAL, 0, 0, 0,
                errorMessage = err.localizedMessage ?: "Unable to read CSV file"
            )
        }

        val parsed = parseCsvContent(text)
        repository.saveParsedBatch(parsed.items, IngestionChannel.MANUAL, parsed.scannedRows)
    }

    data class CsvParseResult(val items: List<ParsedExpense>, val scannedRows: Int)

    fun parseCsvContent(content: String): CsvParseResult {
        val lines = content.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.size < 2) return CsvParseResult(emptyList(), 0)

        var headerIdx = -1
        var headerCols: List<String> = emptyList()
        for (i in lines.indices.take(15)) {
            val cols = parseCsvLine(lines[i]).map { it.lowercase().trim() }
            val hasDate = cols.any { it.contains("date") }
            val hasAmount = cols.any {
                it.contains("amount") || it.contains("debit") || it.contains("withdrawal") || it.contains("amt")
            }
            if (hasDate && hasAmount) {
                headerIdx = i
                headerCols = cols
                break
            }
        }
        if (headerIdx == -1) return CsvParseResult(emptyList(), 0)

        val dateCol = headerCols.indexOfFirst { it.contains("date") }
        val descCol = headerCols.indexOfFirst {
            it.contains("merchant") || it.contains("description") || it.contains("narration") ||
                it.contains("particular") || it.contains("detail") || it.contains("recipient") || it.contains("paid to")
        }
        val amountCol = headerCols.indexOfFirst { it.contains("amount") || it == "amt" }
        val debitCol = headerCols.indexOfFirst { it.contains("debit") || it.contains("withdrawal") }
        val creditCol = headerCols.indexOfFirst { it.contains("credit") || it.contains("deposit") }
        val typeCol = headerCols.indexOfFirst { it.contains("type") || it.contains("dr/cr") }
        val sourceCol = headerCols.indexOfFirst { it.contains("source") || it.contains("account") || it.contains("bank") }
        val refCol = headerCols.indexOfFirst { it.contains("ref") || it.contains("utr") || it.contains("transaction id") }
        val categoryCol = headerCols.indexOfFirst { it.contains("category") }

        val items = mutableListOf<ParsedExpense>()
        var scanned = 0

        for (line in lines.drop(headerIdx + 1)) {
            val cols = parseCsvLine(line)
            if (cols.size < 2) continue
            scanned++

            val dateStr = cols.getOrNull(dateCol).orEmpty().trim()
            val timestamp = parseDate(dateStr) ?: continue

            val rawDesc = if (descCol >= 0) cols.getOrNull(descCol).orEmpty() else ""
            val rawType = if (typeCol >= 0) cols.getOrNull(typeCol).orEmpty().lowercase() else ""
            val rawSource = if (sourceCol >= 0) cols.getOrNull(sourceCol).orEmpty() else ""
            val refId = if (refCol >= 0) cols.getOrNull(refCol)?.trim()?.takeIf { it.isNotBlank() } else null

            var isRefund = rawType.contains("credit") || rawType.contains("refund") || rawType == "cr"
            val amountPaise: Long? = when {
                debitCol >= 0 && cols.getOrNull(debitCol).orEmpty().any { it.isDigit() } -> {
                    isRefund = false
                    CurrencyFormatter.parseRupeesToPaise(cols[debitCol])
                }
                creditCol >= 0 && cols.getOrNull(creditCol).orEmpty().any { it.isDigit() } -> {
                    isRefund = true
                    CurrencyFormatter.parseRupeesToPaise(cols[creditCol])
                }
                amountCol >= 0 -> {
                    val raw = cols.getOrNull(amountCol).orEmpty().trim()
                    if (raw.startsWith("-")) {
                        CurrencyFormatter.parseRupeesToPaise(raw.removePrefix("-"))
                    } else {
                        CurrencyFormatter.parseRupeesToPaise(raw)
                    }
                }
                else -> null
            }

            if (amountPaise == null || amountPaise <= 0L) continue

            val merchant = MerchantCategorizer.cleanMerchantName(
                rawDesc.ifBlank { "Imported Transaction" }
            )
            val source = detectSource(rawSource, rawDesc)
            val category = if (categoryCol >= 0) {
                val catName = cols.getOrNull(categoryCol).orEmpty().lowercase()
                ExpenseCategory.entries.firstOrNull {
                    catName.contains(it.name.lowercase()) || catName.contains(it.displayName.substringBefore(" ").lowercase())
                } ?: MerchantCategorizer.categorize(merchant, rawDesc, source == ExpenseSource.PHONEPE_UPI)
            } else {
                MerchantCategorizer.categorize(merchant, rawDesc, source == ExpenseSource.PHONEPE_UPI)
            }

            val fp = ParserHelpers.buildFingerprint(
                source = source,
                amountPaise = amountPaise,
                timestampMillis = timestamp,
                merchant = merchant,
                referenceId = refId,
                accountLast4 = ParserHelpers.extractCardLast4("$rawSource $rawDesc")
            )

            items.add(
                ParsedExpense(
                    amountPaise = amountPaise,
                    merchant = merchant,
                    category = category,
                    source = source,
                    channel = IngestionChannel.MANUAL,
                    accountLast4 = ParserHelpers.extractCardLast4("$rawSource $rawDesc"),
                    referenceId = refId,
                    timestampMillis = timestamp,
                    isRefundOrCredit = isRefund,
                    rawSnippet = rawDesc.take(200),
                    sourceFingerprint = fp
                )
            )
        }

        return CsvParseResult(items, scanned)
    }

    private fun detectSource(sourceCol: String, desc: String): ExpenseSource {
        val text = "$sourceCol $desc".lowercase()
        return when {
            text.contains("icici") && (text.contains("card") || text.contains("credit")) -> ExpenseSource.ICICI_CARD
            text.contains("axis") && (text.contains("card") || text.contains("credit")) -> ExpenseSource.AXIS_CARD
            text.contains("phonepe") || text.contains("ybl") || text.contains("ibl") || text.contains("axl") -> ExpenseSource.PHONEPE_UPI
            text.contains("upi") -> ExpenseSource.OTHER_UPI
            text.contains("icici") -> ExpenseSource.ICICI_CARD
            text.contains("axis") -> ExpenseSource.AXIS_CARD
            else -> ExpenseSource.MANUAL
        }
    }

    private fun parseDate(raw: String): Long? {
        val cleaned = raw.trim().substringBefore("T").substringBefore(" ").take(20)
        for (fmt in dateFormats) {
            val d = runCatching { LocalDate.parse(cleaned, fmt) }.getOrNull()
            if (d != null) {
                return ZonedDateTime.of(d, LocalTime.NOON, DateUtils.indiaZone).toInstant().toEpochMilli()
            }
        }
        return null
    }

    internal fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    result.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(c)
            }
            i++
        }
        result.add(sb.toString())
        return result
    }
}
