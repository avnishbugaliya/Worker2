package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ScheduledTaskEntity
import com.example.data.model.AiProvider
import com.example.ui.components.PrecisionCard
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ChronoMint
import com.example.ui.theme.ChronoMintDim
import com.example.ui.theme.CoralSignal
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ElectricIndigoDim
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineStrong
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceLow
import com.example.ui.viewmodel.TaskDraft
import com.example.util.TimeUtils
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorScreen(
    initialDraft: TaskDraft,
    existingTasks: List<ScheduledTaskEntity>,
    onSave: (TaskDraft) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onCancel() }

    var title by remember(initialDraft) { mutableStateOf(initialDraft.title) }
    var provider by remember(initialDraft) { mutableStateOf(initialDraft.provider) }
    var modelName by remember(initialDraft) { mutableStateOf(initialDraft.modelName) }
    var systemPrompt by remember(initialDraft) { mutableStateOf(initialDraft.systemPrompt) }
    var mainPrompt by remember(initialDraft) { mutableStateOf(initialDraft.mainPrompt) }
    var scheduledMillis by remember(initialDraft) { mutableLongStateOf(initialDraft.scheduledTimeMillis) }
    var repeatDaily by remember(initialDraft) { mutableStateOf(initialDraft.repeatDaily) }
    var maxRetries by remember(initialDraft) { mutableIntStateOf(initialDraft.maxRetries) }
    var dependsOnTaskId by remember(initialDraft) { mutableStateOf(initialDraft.dependsOnTaskId) }

    var activePreset by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showChainMenu by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val availableParents = remember(existingTasks, initialDraft.id) {
        existingTasks.filter { it.id != initialDraft.id }
    }
    val selectedParent = availableParents.firstOrNull { it.id == dependsOnTaskId }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = SurfaceBase,
        unfocusedContainerColor = SurfaceLow,
        focusedBorderColor = ChronoMint,
        unfocusedBorderColor = OutlineSubtle,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = ChronoMint,
        unfocusedLabelColor = SlateTextSecondary,
        cursorColor = ChronoMint,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .imePadding(),
    ) {
        // Sticky Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("editor_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = if (initialDraft.id == 0L) "New Scheduled Task" else "Edit Task",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Button(
                onClick = {
                    if (mainPrompt.isBlank()) {
                        validationError = "Main prompt is required."
                        return@Button
                    }
                    validationError = null
                    onSave(
                        TaskDraft(
                            id = initialDraft.id,
                            title = title.trim().ifBlank { "Scheduled Prompt" },
                            provider = provider,
                            modelName = modelName.trim().ifBlank { provider.defaultModel },
                            systemPrompt = systemPrompt.trim(),
                            mainPrompt = mainPrompt.trim(),
                            scheduledTimeMillis = scheduledMillis,
                            repeatDaily = repeatDaily,
                            maxRetries = maxRetries,
                            dependsOnTaskId = dependsOnTaskId,
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChronoMint,
                    contentColor = AmoledBlack,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .padding(end = 8.dp)
                    .height(48.dp)
                    .testTag("editor_save_button"),
            ) {
                Text("Arm Task", style = MaterialTheme.typography.labelLarge)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (validationError != null) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = CoralSignal.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CoralSignal.copy(alpha = 0.4f)),
                    ) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralSignal,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            // Title & Provider
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Task Title") },
                        placeholder = { Text("e.g. 01:48 AM Rate-Limit Audit") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_title_input"),
                    )

                    Text(
                        text = "AI PROVIDER",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateTextMuted,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AiProvider.entries.forEach { item ->
                            val selected = provider == item
                            val accent = if (item == AiProvider.GEMINI) ChronoMint else ElectricIndigo
                            val bg = if (item == AiProvider.GEMINI) ChronoMintDim else ElectricIndigoDim
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable {
                                        provider = item
                                        if (modelName.isBlank() ||
                                            AiProvider.entries.any { it.defaultModel == modelName }
                                        ) {
                                            modelName = item.defaultModel
                                        }
                                    }
                                    .testTag("editor_provider_${item.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) bg else SurfaceLow,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else OutlineSubtle,
                                ),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = item.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) accent else SlateTextSecondary,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        label = { Text("Model Name") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_model_input"),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        provider.suggestedModels.forEach { suggestion ->
                            FilterChip(
                                selected = modelName == suggestion,
                                onClick = { modelName = suggestion },
                                label = {
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChronoMintDim,
                                    selectedLabelColor = ChronoMint,
                                    containerColor = SurfaceLow,
                                    labelColor = SlateTextSecondary,
                                ),
                            )
                        }
                    }
                }
            }

            // Exact Schedule Card
            item {
                PrecisionCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    borderColor = ChronoMint.copy(alpha = 0.25f),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "EXACT EXECUTION TIME",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChronoMint,
                            )
                            Text(
                                text = TimeUtils.formatDateTimeCompact(scheduledMillis),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        // Quick Presets: +1h, 01:48 AM, 06:30 AM, Custom
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            FilterChip(
                                selected = activePreset == "+1h",
                                onClick = {
                                    activePreset = "+1h"
                                    scheduledMillis = TimeUtils.plusHoursMillis(1)
                                },
                                label = { Text("+1h", style = MaterialTheme.typography.labelMedium) },
                                colors = presetChipColors(),
                                modifier = Modifier.testTag("preset_plus_1h"),
                            )
                            FilterChip(
                                selected = activePreset == "01:48",
                                onClick = {
                                    activePreset = "01:48"
                                    scheduledMillis = TimeUtils.nextOccurrenceMillis(1, 48)
                                },
                                label = { Text("01:48 AM", style = MaterialTheme.typography.labelMedium) },
                                colors = presetChipColors(),
                                modifier = Modifier.testTag("preset_0148"),
                            )
                            FilterChip(
                                selected = activePreset == "06:30",
                                onClick = {
                                    activePreset = "06:30"
                                    scheduledMillis = TimeUtils.nextOccurrenceMillis(6, 30)
                                },
                                label = { Text("06:30 AM", style = MaterialTheme.typography.labelMedium) },
                                colors = presetChipColors(),
                                modifier = Modifier.testTag("preset_0630"),
                            )
                            FilterChip(
                                selected = activePreset == "custom",
                                onClick = {
                                    activePreset = "custom"
                                    showDatePicker = true
                                },
                                label = { Text("Custom", style = MaterialTheme.typography.labelMedium) },
                                colors = presetChipColors(),
                                modifier = Modifier.testTag("preset_custom"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable {
                                        activePreset = "custom"
                                        showDatePicker = true
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, OutlineStrong),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        tint = ChronoMint,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = TimeUtils.formatDateShort(scheduledMillis),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable {
                                        activePreset = "custom"
                                        showTimePicker = true
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, OutlineStrong),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = ChronoMint,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = TimeUtils.formatClockTime(scheduledMillis),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = "Repeat Daily",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Re-arm exact alarm automatically for +24h after completion",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateTextSecondary,
                                )
                            }
                            Switch(
                                checked = repeatDaily,
                                onCheckedChange = { repeatDaily = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AmoledBlack,
                                    checkedTrackColor = ChronoMint,
                                ),
                                modifier = Modifier.testTag("editor_repeat_switch"),
                            )
                        }
                    }
                }
            }

            // Prompts Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = systemPrompt,
                        onValueChange = { systemPrompt = it },
                        label = { Text("System Prompt (Optional)") },
                        placeholder = { Text("Define role, tone, or Markdown schema...") },
                        minLines = 2,
                        maxLines = 5,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_system_prompt_input"),
                    )

                    OutlinedTextField(
                        value = mainPrompt,
                        onValueChange = {
                            mainPrompt = it
                            if (validationError != null && it.isNotBlank()) validationError = null
                        },
                        label = { Text("Main Prompt *") },
                        placeholder = { Text("Write the prompt to fire autonomously. Use {{prev_output}} if chained.") },
                        minLines = 4,
                        maxLines = 10,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_main_prompt_input"),
                    )
                }
            }

            // Retries & Task Chaining Card
            item {
                PrecisionCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Max Retries (429 / 5xx)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Exponential backoff honoring Retry-After headers",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateTextSecondary,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                IconButton(
                                    onClick = { maxRetries = (maxRetries - 1).coerceAtLeast(0) },
                                    modifier = Modifier.testTag("retries_minus_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Decrease retries",
                                        tint = SlateTextSecondary,
                                    )
                                }
                                Text(
                                    text = maxRetries.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                    color = ChronoMint,
                                )
                                IconButton(
                                    onClick = { maxRetries = (maxRetries + 1).coerceAtMost(6) },
                                    modifier = Modifier.testTag("retries_plus_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Increase retries",
                                        tint = ChronoMint,
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "OPTIONAL TASK CHAINING",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricIndigo,
                            )
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .clickable { showChainMenu = true }
                                        .testTag("editor_chain_selector"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selectedParent != null) ElectricIndigo.copy(alpha = 0.55f) else OutlineStrong,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Link,
                                            contentDescription = null,
                                            tint = if (selectedParent != null) ElectricIndigo else SlateTextMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = selectedParent?.title ?: "None (standalone prompt)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (selectedParent != null) MaterialTheme.colorScheme.onSurface else SlateTextSecondary,
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showChainMenu,
                                    onDismissRequest = { showChainMenu = false },
                                    modifier = Modifier.background(SurfaceElevated),
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("None (standalone prompt)") },
                                        onClick = {
                                            dependsOnTaskId = null
                                            showChainMenu = false
                                        },
                                    )
                                    availableParents.forEach { candidate ->
                                        DropdownMenuItem(
                                            text = {
                                                Text("${candidate.title} (${TimeUtils.formatClockTime(candidate.scheduledTimeMillis)})")
                                            },
                                            onClick = {
                                                dependsOnTaskId = candidate.id
                                                if (!mainPrompt.contains("{{prev_output}}")) {
                                                    mainPrompt = if (mainPrompt.isBlank()) {
                                                        "Using the output below:\n\n{{prev_output}}"
                                                    } else {
                                                        "$mainPrompt\n\nContext from previous task:\n{{prev_output}}"
                                                    }
                                                }
                                                showChainMenu = false
                                            },
                                        )
                                    }
                                }
                            }
                            if (selectedParent != null) {
                                Text(
                                    text = "Latest Vault output of \"${selectedParent.title}\" will replace {{prev_output}} automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateTextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val cal = remember(scheduledMillis) { Calendar.getInstance().apply { timeInMillis = scheduledMillis } }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = scheduledMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            cal.set(
                                utcCal.get(Calendar.YEAR),
                                utcCal.get(Calendar.MONTH),
                                utcCal.get(Calendar.DAY_OF_MONTH),
                            )
                            scheduledMillis = cal.timeInMillis
                        }
                        showDatePicker = false
                        showTimePicker = true
                    }
                ) {
                    Text("Next: Time", color = ChronoMint)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = SlateTextSecondary)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = remember(scheduledMillis) { Calendar.getInstance().apply { timeInMillis = scheduledMillis } }
        val timePickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = SurfaceElevated,
            title = { Text("Select Execution Time", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(
                        state = timePickerState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = SurfaceLow,
                            selectorColor = ChronoMint,
                            timeSelectorSelectedContainerColor = ChronoMintDim,
                            timeSelectorSelectedContentColor = ChronoMint,
                            periodSelectorSelectedContainerColor = ChronoMintDim,
                            periodSelectorSelectedContentColor = ChronoMint,
                        ),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        cal.set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        cal.set(Calendar.MINUTE, timePickerState.minute)
                        cal.set(Calendar.SECOND, 0)
                        cal.set(Calendar.MILLISECOND, 0)
                        scheduledMillis = cal.timeInMillis
                        showTimePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChronoMint,
                        contentColor = AmoledBlack,
                    ),
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = SlateTextSecondary)
                }
            },
        )
    }
}

@Composable
private fun presetChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = ChronoMintDim,
    selectedLabelColor = ChronoMint,
    containerColor = SurfaceElevated,
    labelColor = SlateTextSecondary,
)
