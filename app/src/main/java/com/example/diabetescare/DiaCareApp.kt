package com.example.diabetescare

import android.app.Application
import com.example.diabetescare.di.AppContainer
import com.example.diabetescare.reminders.ReminderReceiver

class DiaCareApp : Application() {
    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderReceiver.createChannel(this)
    }
}
