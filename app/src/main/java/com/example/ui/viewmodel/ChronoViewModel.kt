package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ChronoPromptApp
import com.example.data.local.ExecutionLogEntity
import com.example.data.local.OutputEntryEntity
import com.example.data.local.ScheduledTaskEntity
import com.example.data.model.AiProvider
import com.example.data.model.TaskStatus
import com.example.data.network.ConnectionTestResult
import com.example.data.prefs.ApiSettings
import com.example.execution.ExactAlarmScheduler
import com.example.execution.TaskExecutionWorker
import com.example.util.PermissionHealth
import com.example.util.PermissionUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TaskDraft(
    val id: Long = 0L,
    val title: String = "",
    val provider: AiProvider = AiProvider.GEMINI,
    val modelName: String = AiProvider.GEMINI.defaultModel,
    val systemPrompt: String = "",
    val mainPrompt: String = "",
    val scheduledTimeMillis: Long = System.currentTimeMillis() + 3_600_000L,
    val repeatDaily: Boolean = false,
    val maxRetries: Int = 3,
    val dependsOnTaskId: Long? = null,
)

class ChronoViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as ChronoPromptApp).container
    private val repository = container.repository
    private val settingsRepo = container.settingsRepository
    private val aiClient = container.aiClient

    val tasks: StateFlow<List<ScheduledTaskEntity>> = repository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val logs: StateFlow<List<ExecutionLogEntity>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val outputs: StateFlow<List<OutputEntryEntity>> = repository.allOutputs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val settings: StateFlow<ApiSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), ApiSettings())

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _permissionHealth = MutableStateFlow(PermissionUtils.getHealth(application))
    val permissionHealth: StateFlow<PermissionHealth> = _permissionHealth.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

    private val _connectionTestResult = MutableStateFlow<ConnectionTestResult?>(null)
    val connectionTestResult: StateFlow<ConnectionTestResult?> = _connectionTestResult.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                _nowMillis.value = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    fun refreshPermissions() {
        _permissionHealth.value = PermissionUtils.getHealth(getApplication())
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun saveTask(draft: TaskDraft, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val isNew = draft.id == 0L
            val targetTime = draft.scheduledTimeMillis.coerceAtLeast(System.currentTimeMillis() + 30_000L)
            val entity = ScheduledTaskEntity(
                id = draft.id,
                title = draft.title.trim().ifBlank { "Scheduled Prompt" },
                provider = draft.provider.name,
                modelName = draft.modelName.trim().ifBlank { draft.provider.defaultModel },
                systemPrompt = draft.systemPrompt.trim(),
                mainPrompt = draft.mainPrompt.trim(),
                scheduledTimeMillis = targetTime,
                repeatDaily = draft.repeatDaily,
                maxRetries = draft.maxRetries.coerceIn(0, 6),
                dependsOnTaskId = draft.dependsOnTaskId,
                status = TaskStatus.QUEUED.name,
                isPaused = false,
                attemptCount = 0,
                updatedAt = System.currentTimeMillis(),
            )
            val savedId = repository.saveTask(entity)
            val persisted = entity.copy(id = savedId)
            val alarmOk = ExactAlarmScheduler.schedule(getApplication(), persisted)
            repository.appendLog(
                taskId = savedId,
                taskTitle = persisted.title,
                status = TaskStatus.QUEUED.name,
                message = if (alarmOk) {
                    val exact = ExactAlarmScheduler.canScheduleExactAlarms(getApplication())
                    if (isNew) {
                        if (exact) "Scheduled with exact alarm (setExactAndAllowWhileIdle)"
                        else "Scheduled (grant Exact Alarm permission for Doze precision)"
                    } else {
                        "Updated schedule and re-armed alarm"
                    }
                } else {
                    "Saved task, but failed to register OS alarm"
                },
            )
            _snackbarMessage.value = if (isNew) "Task scheduled" else "Task updated"
            onComplete()
        }
    }

    fun togglePause(task: ScheduledTaskEntity) {
        viewModelScope.launch {
            val pausing = !task.isPaused
            if (pausing) {
                ExactAlarmScheduler.cancel(getApplication(), task.id)
                repository.updateTask(
                    task.copy(
                        isPaused = true,
                        status = TaskStatus.PAUSED.name,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
                repository.appendLog(
                    taskId = task.id,
                    taskTitle = task.title,
                    status = TaskStatus.PAUSED.name,
                    message = "Paused by user — alarm cancelled.",
                )
                _snackbarMessage.value = "Paused \"${task.title}\""
            } else {
                val nextTime = if (task.scheduledTimeMillis <= System.currentTimeMillis() + 30_000L) {
                    System.currentTimeMillis() + 3_600_000L
                } else {
                    task.scheduledTimeMillis
                }
                val resumed = task.copy(
                    isPaused = false,
                    status = TaskStatus.QUEUED.name,
                    scheduledTimeMillis = nextTime,
                    updatedAt = System.currentTimeMillis(),
                )
                repository.updateTask(resumed)
                ExactAlarmScheduler.schedule(getApplication(), resumed)
                repository.appendLog(
                    taskId = task.id,
                    taskTitle = task.title,
                    status = TaskStatus.QUEUED.name,
                    message = "Resumed — exact alarm re-armed.",
                )
                _snackbarMessage.value = "Resumed \"${task.title}\""
            }
        }
    }

    fun runNow(task: ScheduledTaskEntity) {
        viewModelScope.launch {
            repository.updateTaskStatus(
                id = task.id,
                status = TaskStatus.WAKING_UP.name,
                attemptCount = 0,
                lastError = null,
            )
            repository.appendLog(
                taskId = task.id,
                taskTitle = task.title,
                status = TaskStatus.WAKING_UP.name,
                message = "Manual run triggered — dispatching worker.",
            )
            TaskExecutionWorker.enqueueImmediate(getApplication(), task.id)
            _snackbarMessage.value = "Running \"${task.title}\" now…"
        }
    }

    fun duplicateTask(task: ScheduledTaskEntity) {
        viewModelScope.launch {
            val copy = task.copy(
                id = 0L,
                title = "${task.title} (Copy)",
                scheduledTimeMillis = (task.scheduledTimeMillis).coerceAtLeast(System.currentTimeMillis() + 3_600_000L),
                status = TaskStatus.QUEUED.name,
                isPaused = false,
                attemptCount = 0,
                lastOutputPreview = null,
                lastError = null,
                lastRunAt = null,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
            )
            val newId = repository.saveTask(copy)
            ExactAlarmScheduler.schedule(getApplication(), copy.copy(id = newId))
            repository.appendLog(
                taskId = newId,
                taskTitle = copy.title,
                status = TaskStatus.QUEUED.name,
                message = "Duplicated from \"${task.title}\" and armed alarm.",
            )
            _snackbarMessage.value = "Duplicated \"${task.title}\""
        }
    }

    fun deleteTask(task: ScheduledTaskEntity) {
        viewModelScope.launch {
            ExactAlarmScheduler.cancel(getApplication(), task.id)
            repository.deleteTaskById(task.id)
            _snackbarMessage.value = "Deleted \"${task.title}\""
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
            _snackbarMessage.value = "Execution log cleared"
        }
    }

    fun deleteOutput(output: OutputEntryEntity) {
        viewModelScope.launch {
            repository.deleteOutputById(output.id)
            _snackbarMessage.value = "Removed output from Vault"
        }
    }

    fun saveProviderSettings(
        provider: AiProvider,
        apiKey: String,
        baseUrl: String,
        defaultModel: String,
    ) {
        viewModelScope.launch {
            settingsRepo.saveProviderConfig(provider, apiKey, baseUrl, defaultModel)
            _snackbarMessage.value = "${provider.displayName} settings encrypted & saved"
        }
    }

    fun saveEngineSettings(
        defaultMaxRetries: Int,
        silentMorningNotification: Boolean,
        wakeLockTimeoutMinutes: Int,
    ) {
        viewModelScope.launch {
            settingsRepo.updateEngineSettings(
                defaultMaxRetries = defaultMaxRetries,
                silentMorningNotification = silentMorningNotification,
                wakeLockTimeoutMinutes = wakeLockTimeoutMinutes,
            )
        }
    }

    fun testConnection(
        provider: AiProvider,
        apiKey: String,
        baseUrl: String,
    ) {
        viewModelScope.launch {
            _isTestingConnection.value = true
            _connectionTestResult.value = null
            val res = aiClient.testConnection(provider, apiKey, baseUrl)
            _connectionTestResult.value = res
            _isTestingConnection.value = false
        }
    }

    fun clearConnectionResult() {
        _connectionTestResult.value = null
    }

    fun markOnboardingSeen() {
        viewModelScope.launch {
            settingsRepo.markOnboardingSeen()
        }
    }
}
