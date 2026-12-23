package com.rupeelens.tracker.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.rupeelens.tracker.RupeeLensApp
import com.rupeelens.tracker.data.model.IngestionChannel
import com.rupeelens.tracker.parser.SmsExpenseParser
import com.rupeelens.tracker.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val sender = messages.firstOrNull()?.displayOriginatingAddress.orEmpty()
        val fullBody = messages.joinToString(separator = "") { it.displayMessageBody.orEmpty() }
        val timestamp = messages.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()

        val parsed = SmsExpenseParser.parse(
            sender = sender,
            body = fullBody,
            receivedMillis = timestamp,
            channel = IngestionChannel.SMS
        ) ?: return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = appContext as RupeeLensApp
                val inserted = app.repository.saveParsed(parsed)
                if (inserted) {
                    app.preferences.setLastSmsSyncMillis(System.currentTimeMillis())
                    WidgetUpdater.updateAll(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
