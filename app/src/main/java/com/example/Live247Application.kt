package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.service.BroadcastScheduler

class Live247Application : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        BroadcastScheduler.ensureNotificationChannels(this)
    }
}
