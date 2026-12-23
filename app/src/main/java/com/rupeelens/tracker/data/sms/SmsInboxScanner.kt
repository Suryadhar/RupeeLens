package com.rupeelens.tracker.data.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.rupeelens.tracker.data.ExpenseRepository
import com.rupeelens.tracker.data.model.IngestionChannel
import com.rupeelens.tracker.data.model.ParsedExpense
import com.rupeelens.tracker.data.model.SyncResult
import com.rupeelens.tracker.parser.SmsExpenseParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsInboxScanner(private val context: Context) {

    fun hasSmsPermission(): Boolean {
        val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        return read
    }

    suspend fun scanAndImport(
        repository: ExpenseRepository,
        lookbackDays: Int = 90
    ): SyncResult = withContext(Dispatchers.IO) {
        if (!hasSmsPermission()) {
            return@withContext SyncResult(
                channel = IngestionChannel.SMS,
                scannedCount = 0,
                importedCount = 0,
                duplicateCount = 0,
                errorMessage = "SMS permission not granted"
            )
        }

        val sinceMillis = System.currentTimeMillis() - (lookbackDays.toLong() * 24L * 60L * 60L * 1000L)
        val parsed = mutableListOf<ParsedExpense>()
        var scannedCount = 0

        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val selection = "${Telephony.Sms.DATE} >= ?"
        val selectionArgs = arrayOf(sinceMillis.toString())
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        runCatching {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val addressIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)

                while (cursor.moveToNext()) {
                    scannedCount++
                    val sender = if (addressIdx >= 0) cursor.getString(addressIdx).orEmpty() else ""
                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                    val dateMillis = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()

                    if (!isLikelyFinancialSms(sender, body)) continue

                    SmsExpenseParser.parse(
                        sender = sender,
                        body = body,
                        receivedMillis = dateMillis,
                        channel = IngestionChannel.SMS
                    )?.let { parsed.add(it) }
                }
            }
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "Failed to read SMS inbox"
            repository.logSyncError(IngestionChannel.SMS, msg)
            return@withContext SyncResult(
                channel = IngestionChannel.SMS,
                scannedCount = scannedCount,
                importedCount = 0,
                duplicateCount = 0,
                errorMessage = msg
            )
        }

        repository.saveParsedBatch(parsed, IngestionChannel.SMS, scannedCount)
    }

    private fun isLikelyFinancialSms(sender: String, body: String): Boolean {
        val s = sender.lowercase()
        val b = body.lowercase()
        // Quick fast-path filter before running regex parser
        val senderMatches = s.contains("icici") || s.contains("axis") ||
            s.contains("phonpe") || s.contains("phonepe") ||
            s.contains("upi") || s.contains("hdfc") || s.contains("sbi") ||
            s.contains("kotak") || s.contains("paytm") || s.contains("bank")
        val bodyMatches = b.contains("phonepe") || b.contains("upi") ||
            b.contains("icici") || b.contains("axis") ||
            b.contains("debited") || b.contains("spent") || b.contains("paid rs") ||
            b.contains("paid inr") || b.contains("paid ₹") || b.contains("credit card")
        return senderMatches || bodyMatches
    }
}
