package com.rupeelens.tracker.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rupeelens.tracker.RupeeLensApp
import com.rupeelens.tracker.widget.WidgetUpdater
import java.util.concurrent.TimeUnit

class ExpenseSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? RupeeLensApp ?: return Result.failure()
        val prefs = app.preferences.state.value

        if (app.smsScanner.hasSmsPermission()) {
            app.smsScanner.scanAndImport(app.repository, lookbackDays = 30)
            app.preferences.setLastSmsSyncMillis(System.currentTimeMillis())
        }

        val token = app.preferences.getGmailAccessToken()
        if (!token.isNullOrBlank()) {
            val res = app.gmailClient.syncExpenseEmails(token, app.repository, lookbackDays = 30)
            if (res.errorMessage == null) {
                app.preferences.setLastGmailSyncMillis(System.currentTimeMillis())
            }
        }

        if (prefs.autoSyncEnabled) {
            WidgetUpdater.updateAll(applicationContext)
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "rupeelens_periodic_sync"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ExpenseSyncWorker>(4, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
