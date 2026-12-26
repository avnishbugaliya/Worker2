package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.execution.NotificationHelper

class ChronoPromptApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        container = AppContainer(this)
    }
}
