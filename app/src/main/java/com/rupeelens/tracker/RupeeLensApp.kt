package com.rupeelens.tracker

import android.app.Application
import com.rupeelens.tracker.data.ExpenseRepository
import com.rupeelens.tracker.data.db.RupeeLensDatabase
import com.rupeelens.tracker.data.gmail.GmailApiClient
import com.rupeelens.tracker.data.prefs.PreferencesRepository
import com.rupeelens.tracker.data.sms.SmsInboxScanner
import com.rupeelens.tracker.worker.ExpenseSyncWorker

class RupeeLensApp : Application() {

    lateinit var database: RupeeLensDatabase
        private set
    lateinit var repository: ExpenseRepository
        private set
    lateinit var preferences: PreferencesRepository
        private set
    lateinit var smsScanner: SmsInboxScanner
        private set
    lateinit var gmailClient: GmailApiClient
        private set

    override fun onCreate() {
        super.onCreate()
        database = RupeeLensDatabase.getInstance(this)
        repository = ExpenseRepository(database.expenseDao())
        preferences = PreferencesRepository(this)
        smsScanner = SmsInboxScanner(this)
        gmailClient = GmailApiClient()

        if (preferences.state.value.autoSyncEnabled) {
            ExpenseSyncWorker.schedule(this)
        }
    }
}
