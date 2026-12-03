package com.example.creditflow

import android.app.Application
import com.example.creditflow.data.local.AttachmentStorageManager
import com.example.creditflow.data.local.CreditFlowDatabase
import com.example.creditflow.data.local.UserPreferencesRepository
import com.example.creditflow.data.repository.CreditFlowRepository
import com.example.creditflow.notifications.CollectionReminderWorker
import com.example.creditflow.notifications.ReminderScheduler

class CreditFlowApplication : Application() {

    lateinit var database: CreditFlowDatabase
        private set

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var attachmentStorageManager: AttachmentStorageManager
        private set

    lateinit var reminderScheduler: ReminderScheduler
        private set

    lateinit var repository: CreditFlowRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = CreditFlowDatabase.getInstance(this)
        preferencesRepository = UserPreferencesRepository(this)
        attachmentStorageManager = AttachmentStorageManager(this)
        reminderScheduler = ReminderScheduler(this)
        CollectionReminderWorker.ensureChannel(this)
        repository = CreditFlowRepository(
            database = database,
            preferencesRepository = preferencesRepository,
            reminderScheduler = reminderScheduler
        )
    }
}
