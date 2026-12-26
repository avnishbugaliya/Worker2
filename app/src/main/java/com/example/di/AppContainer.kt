package com.example.di

import android.content.Context
import com.example.data.local.ChronoDatabase
import com.example.data.local.ChronoRepository
import com.example.data.network.AiClient
import com.example.data.prefs.SettingsRepository
import com.example.execution.TaskRunner

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: ChronoDatabase = ChronoDatabase.getInstance(appContext)
    val repository: ChronoRepository = ChronoRepository(
        taskDao = database.taskDao(),
        logDao = database.executionLogDao(),
        outputDao = database.outputDao(),
    )
    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
    val aiClient: AiClient = AiClient()
    val taskRunner: TaskRunner = TaskRunner(
        context = appContext,
        repository = repository,
        settingsRepository = settingsRepository,
        aiClient = aiClient,
    )
}
