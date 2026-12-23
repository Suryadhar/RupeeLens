package com.rupeelens.tracker.data.gmail

import android.util.Base64
import com.rupeelens.tracker.data.ExpenseRepository
import com.rupeelens.tracker.data.model.IngestionChannel
import com.rupeelens.tracker.data.model.ParsedExpense
import com.rupeelens.tracker.data.model.SyncResult
import com.rupeelens.tracker.parser.GmailEmailParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class GmailApiClient {

    suspend fun fetchEmailAddress(accessToken: String): String? = withContext(Dispatchers.IO) {
        val json = httpGetJson("https://gmail.googleapis.com/gmail/v1/users/me/profile", accessToken)
            .getOrNull() ?: return@withContext null
        json.optString("emailAddress").takeIf { it.isNotBlank() }
    }

    suspend fun syncExpenseEmails(
        accessToken: String,
        repository: ExpenseRepository,
        lookbackDays: Int = 90,
        maxMessages: Int = 80
    ): SyncResult = withContext(Dispatchers.IO) {
        val query = "(from:icicibank.com OR from:axisbank.com OR from:phonepe.com OR from:hdfcbank.net OR from:hdfcbank.com OR from:sbi.co.in OR from:kotak.com OR subject:PhonePe OR subject:UPI) " +
            "(debited OR spent OR transaction OR \"used for\" OR paid) newer_than:${lookbackDays}d"
        val encodedQuery = URLEncoder.encode(query, Charsets.UTF_8.name())
        val listUrl = "https://gmail.googleapis.com/gmail/v1/users/me/messages?q=$encodedQuery&maxResults=$maxMessages"

        val listResult = httpGetJson(listUrl, accessToken)
        if (listResult.isFailure) {
            val errorMsg = listResult.exceptionOrNull()?.message ?: "Gmail API request failed"
            repository.logSyncError(IngestionChannel.GMAIL, errorMsg)
            return@withContext SyncResult(
                channel = IngestionChannel.GMAIL,
                scannedCount = 0,
                importedCount = 0,
                duplicateCount = 0,
                errorMessage = errorMsg
            )
        }

        val listJson = listResult.getOrThrow()
        val messages = listJson.optJSONArray("messages") ?: JSONArray()
        val parsed = mutableListOf<ParsedExpense>()
        var scanned = 0

        for (i in 0 until messages.length()) {
            val id = messages.optJSONObject(i)?.optString("id").orEmpty()
            if (id.isBlank()) continue
            scanned++

            val msgUrl = "https://gmail.googleapis.com/gmail/v1/users/me/messages/$id?format=full"
            val msgJson = httpGetJson(msgUrl, accessToken).getOrNull() ?: continue

            val internalDate = msgJson.optString("internalDate").toLongOrNull() ?: System.currentTimeMillis()
            val payload = msgJson.optJSONObject("payload") ?: continue
            val headers = payload.optJSONArray("headers") ?: JSONArray()

            var from = ""
            var subject = ""
            for (h in 0 until headers.length()) {
                val obj = headers.optJSONObject(h) ?: continue
                when (obj.optString("name").lowercase()) {
                    "from" -> from = obj.optString("value")
                    "subject" -> subject = obj.optString("value")
                }
            }

            val body = extractBestBody(payload).ifBlank { msgJson.optString("snippet") }
            GmailEmailParser.parse(
                fromHeader = from,
                subject = subject,
                rawBody = body,
                receivedMillis = internalDate
            )?.let { parsed.add(it) }
        }

        repository.saveParsedBatch(parsed, IngestionChannel.GMAIL, scanned)
    }

    private fun extractBestBody(payload: JSONObject): String {
        val plain = mutableListOf<String>()
        val html = mutableListOf<String>()
        collectBodies(payload, plain, html)
        return when {
            plain.isNotEmpty() -> plain.joinToString("\n")
            html.isNotEmpty() -> html.joinToString("\n")
            else -> ""
        }
    }

    private fun collectBodies(part: JSONObject, plain: MutableList<String>, html: MutableList<String>) {
        val mime = part.optString("mimeType").lowercase()
        val data = part.optJSONObject("body")?.optString("data").orEmpty()
        if (data.isNotBlank()) {
            val decoded = decodeBase64Url(data)
            when {
                mime.startsWith("text/plain") -> plain.add(decoded)
                mime.startsWith("text/html") -> html.add(decoded)
            }
        }
        val parts = part.optJSONArray("parts") ?: return
        for (i in 0 until parts.length()) {
            parts.optJSONObject(i)?.let { collectBodies(it, plain, html) }
        }
    }

    private fun decodeBase64Url(data: String): String {
        return runCatching {
            val bytes = Base64.decode(data, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            String(bytes, Charsets.UTF_8)
        }.getOrDefault("")
    }

    private fun httpGetJson(urlString: String, accessToken: String): Result<JSONObject> = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (code == 401) {
                throw IllegalStateException("Gmail token expired — please reconnect Gmail.")
            }
            if (code !in 200..299) {
                val msg = runCatching {
                    JSONObject(text).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                throw IllegalStateException("Gmail API HTTP $code${if (msg.isNotBlank()) ": $msg" else ""}")
            }
            JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val GMAIL_READONLY_SCOPE = "https://www.googleapis.com/auth/gmail.readonly"
    }
}
