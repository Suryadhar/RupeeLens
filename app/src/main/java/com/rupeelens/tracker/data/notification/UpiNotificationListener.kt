package com.rupeelens.tracker.data.notification

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.rupeelens.tracker.RupeeLensApp
import com.rupeelens.tracker.data.model.IngestionChannel
import com.rupeelens.tracker.parser.SmsExpenseParser
import com.rupeelens.tracker.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class UpiNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (pkg !in TARGET_PACKAGES) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val combined = "$title. $text".trim()
        if (combined.length < 15) return

        val senderHint = when (pkg) {
            "com.phonepe.app" -> "PHONEPE"
            "com.csam.icici.bank.imobile" -> "ICICIB"
            "com.axis.mobile" -> "AXISBK"
            else -> "UPI"
        }

        val parsed = SmsExpenseParser.parse(
            sender = senderHint,
            body = combined,
            receivedMillis = sbn.postTime,
            channel = IngestionChannel.NOTIFICATION
        ) ?: return

        scope.launch {
            val app = applicationContext as? RupeeLensApp ?: return@launch
            val inserted = app.repository.saveParsed(parsed)
            if (inserted) {
                WidgetUpdater.updateAll(applicationContext)
            }
        }
    }

    companion object {
        private val TARGET_PACKAGES = setOf(
            "com.phonepe.app",
            "com.csam.icici.bank.imobile",
            "com.axis.mobile"
        )

        fun isEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            val component = ComponentName(context, UpiNotificationListener::class.java).flattenToString()
            return flat.split(":").any { it.equals(component, ignoreCase = true) }
        }
    }
}
