package com.krooty.app

import android.app.Application
import com.krooty.app.reminder.NotificationHelper
import com.krooty.app.reminder.ReminderScheduler

class KrootyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        ReminderScheduler.rescheduleAll(this)
    }
}
