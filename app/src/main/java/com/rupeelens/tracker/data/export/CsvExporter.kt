package com.rupeelens.tracker.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.rupeelens.tracker.data.db.ExpenseEntity
import com.rupeelens.tracker.parser.DateUtils
import java.io.File
import java.util.Locale

object CsvExporter {
    fun exportAndShare(context: Context, expenses: List<ExpenseEntity>) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "rupeelens_expenses_${DateUtils.currentMonthKey()}.csv")

        val sb = StringBuilder()
        sb.appendLine("Date,Time,Merchant,Category,Source,Channel,Type,Amount (INR),Card/Account Last 4,Reference ID,Notes")
        for (item in expenses) {
            val date = DateUtils.localDateFor(item.timestampMillis).toString()
            val time = DateUtils.formatTime(item.timestampMillis)
            val amount = String.format(Locale.US, "%.2f", item.amountPaise / 100.0)
            val type = if (item.isRefundOrCredit) "Refund/Credit" else "Expense"
            sb.appendLine(
                listOf(
                    date,
                    time,
                    item.merchant,
                    item.categoryEnum.displayName,
                    item.sourceEnum.displayName,
                    item.channelEnum.displayName,
                    type,
                    amount,
                    item.accountLast4.orEmpty(),
                    item.referenceId.orEmpty(),
                    item.notes
                ).joinToString(",") { csvEscape(it) }
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "RupeeLens Expense Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Export Expense CSV"))
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
