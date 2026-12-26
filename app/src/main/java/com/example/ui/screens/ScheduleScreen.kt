package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ScheduledTaskEntity
import com.example.data.model.AiProvider
import com.example.data.model.TaskStatus
import com.example.ui.components.ChronoCountdownRing
import com.example.ui.components.PrecisionCard
import com.example.ui.components.ProviderPill
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberQuartz
import com.example.ui.theme.AmberQuartzDim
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
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceLow
import com.example.ui.viewmodel.TaskDraft
import com.example.util.PermissionHealth
import com.example.util.TimeUtils

private enum class ScheduleFilter(val label: String) {
    ALL("All"),
    QUEUED("Queued"),
    ACTIVE("Active"),
    DONE("Done"),
}

@Composable
fun ScheduleScreen(
    tasks: List<ScheduledTaskEntity>,
    nowMillis: Long,
    permissionHealth: PermissionHealth,
    onCreateTask: (TaskDraft?) -> Unit,
    onEditTask: (ScheduledTaskEntity) -> Unit,
    onRunNow: (ScheduledTaskEntity) -> Unit,
    onTogglePause: (ScheduledTaskEntity) -> Unit,
    onDuplicate: (ScheduledTaskEntity) -> Unit,
    onDelete: (ScheduledTaskEntity) -> Unit,
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(ScheduleFilter.ALL) }
    var pendingDeleteTask by remember { mutableStateOf<ScheduledTaskEntity?>(null) }

    val taskMap = remember(tasks) { tasks.associateBy { it.id } }

    val nextTask = remember(tasks, nowMillis) {
        tasks.filter {
            !it.isPaused && TaskStatus.fromName(it.status) == TaskStatus.QUEUED
        }.minByOrNull { it.scheduledTimeMillis }
    }

    val filteredTasks = remember(tasks, selectedFilter) {
        when (selectedFilter) {
            ScheduleFilter.ALL -> tasks
            ScheduleFilter.QUEUED -> tasks.filter {
                !it.isPaused && TaskStatus.fromName(it.status) == TaskStatus.QUEUED
            }
            ScheduleFilter.ACTIVE -> tasks.filter {
                TaskStatus.fromName(it.status).isActive
            }
            ScheduleFilter.DONE -> tasks.filter {
                val st = TaskStatus.fromName(it.status)
                st == TaskStatus.COMPLETED || st == TaskStatus.FAILED
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header bar
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "CHRONOPROMPT",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Autonomous night-mode scheduler",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary,
                    )
                }

                PermissionHealthPill(
                    health = permissionHealth,
                    onClick = onOpenPermissions,
                    modifier = Modifier.testTag("permission_health_pill"),
                )
            }
        }

        // Hero next countdown card (when a queued task exists)
        if (nextTask != null) {
            item(key = "hero_next") {
                NextExecutionHeroCard(
                    task = nextTask,
                    nowMillis = nowMillis,
                    parentTitle = nextTask.dependsOnTaskId?.let { taskMap[it]?.title },
                    onRunNow = { onRunNow(nextTask) },
                    onEdit = { onEditTask(nextTask) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                )
            }
        }

        // Empty state with generated horology artwork & starter templates
        if (tasks.isEmpty()) {
            item(key = "empty_state") {
                EmptyScheduleShowcase(
                    onUseTemplate = { draft -> onCreateTask(draft) },
                    onNewBlank = { onCreateTask(null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                )
            }
        } else {
            // Filter chips row
            item(key = "filters") {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ScheduleFilter.entries) { filter ->
                        val count = when (filter) {
                            ScheduleFilter.ALL -> tasks.size
                            ScheduleFilter.QUEUED -> tasks.count {
                                !it.isPaused && TaskStatus.fromName(it.status) == TaskStatus.QUEUED
                            }
                            ScheduleFilter.ACTIVE -> tasks.count {
                                TaskStatus.fromName(it.status).isActive
                            }
                            ScheduleFilter.DONE -> tasks.count {
                                val st = TaskStatus.fromName(it.status)
                                st == TaskStatus.COMPLETED || st == TaskStatus.FAILED
                            }
                        }
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = {
                                Text(
                                    text = "${filter.label} ($count)",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChronoMintDim,
                                selectedLabelColor = ChronoMint,
                                containerColor = SurfaceLow,
                                labelColor = SlateTextSecondary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedFilter == filter,
                                borderColor = OutlineSubtle,
                                selectedBorderColor = ChronoMint.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                item(key = "empty_filtered") {
                    PrecisionCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = SlateTextMuted,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = "No ${selectedFilter.label.lowercase()} tasks",
                                style = MaterialTheme.typography.titleMedium,
                                color = SlateTextSecondary,
                            )
                        }
                    }
                }
            } else {
                items(items = filteredTasks, key = { it.id }) { task ->
                    ScheduledTaskCard(
                        task = task,
                        nowMillis = nowMillis,
                        parentTaskTitle = task.dependsOnTaskId?.let { taskMap[it]?.title },
                        onRunNow = { onRunNow(task) },
                        onTogglePause = { onTogglePause(task) },
                        onDuplicate = { onDuplicate(task) },
                        onEdit = { onEditTask(task) },
                        onDelete = { pendingDeleteTask = task },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .animateItem(),
                    )
                }
            }
        }
    }

    pendingDeleteTask?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTask = null },
            containerColor = SurfaceElevated,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = SlateTextSecondary,
            title = { Text("Delete scheduled task?") },
            text = {
                Text("This cancels any armed alarm for \"${target.title}\". Completed outputs already stored in the Vault remain safe.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(target)
                        pendingDeleteTask = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralSignal,
                        contentColor = AmoledBlack,
                    ),
                    modifier = Modifier.testTag("confirm_delete_task_button"),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTask = null }) {
                    Text("Cancel", color = SlateTextSecondary)
                }
            },
        )
    }
}

@Composable
private fun PermissionHealthPill(
    health: PermissionHealth,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allOk = health.allCoreGranted
    val fg = if (allOk) ChronoMint else AmberQuartz
    val bg = if (allOk) ChronoMintDim else AmberQuartzDim
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(100.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(100.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (allOk) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                contentDescription = stringResource(R.string.permissions_cd),
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = if (allOk) "ARMED" else "${health.grantedCount}/3 PERMS",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
            )
        }
    }
}

@Composable
private fun NextExecutionHeroCard(
    task: ScheduledTaskEntity,
    nowMillis: Long,
    parentTitle: String?,
    onRunNow: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val remainingMs = (task.scheduledTimeMillis - nowMillis).coerceAtLeast(0L)
    val totalWindowMs = 24L * 3_600_000L
    val ringProgress = (1f - (remainingMs.toFloat() / totalWindowMs.toFloat())).coerceIn(0.06f, 1f)
    val countdownText = TimeUtils.formatCountdownCompact(task.scheduledTimeMillis, nowMillis)
    val provider = AiProvider.fromName(task.provider)

    PrecisionCard(
        modifier = modifier.clickable(onClick = onEdit),
        borderColor = ChronoMint.copy(alpha = 0.28f),
        containerColor = SurfaceLow,
        cornerRadius = 24.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ChronoMint.copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.2f),
                            radius = size.maxDimension * 0.65f,
                        ),
                    )
                }
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(ChronoMint, CircleShape)
                        )
                        Text(
                            text = "NEXT EXACT ALARM",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChronoMint,
                        )
                    }
                    Text(
                        text = TimeUtils.formatDateTimeCompact(task.scheduledTimeMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateTextSecondary,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ChronoCountdownRing(
                        progress = ringProgress,
                        modifier = Modifier.size(112.dp),
                        strokeWidth = 5.dp,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = countdownText,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = if (countdownText.length > 5) 16.sp else 20.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = ChronoMint,
                            )
                            Text(
                                text = TimeUtils.formatClockTime(task.scheduledTimeMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateTextSecondary,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        ProviderPill(provider = provider, modelName = task.modelName)
                        if (parentTitle != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = null,
                                    tint = ElectricIndigo,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Chained from $parentTitle",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ElectricIndigo,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Button(
                            onClick = onRunNow,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChronoMint,
                                contentColor = AmoledBlack,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_run_now_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Run Now",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduledTaskCard(
    task: ScheduledTaskEntity,
    nowMillis: Long,
    parentTaskTitle: String?,
    onRunNow: () -> Unit,
    onTogglePause: () -> Unit,
    onDuplicate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = TaskStatus.fromName(task.status)
    val provider = AiProvider.fromName(task.provider)
    val borderColor = when {
        status.isActive -> ElectricIndigo.copy(alpha = 0.55f)
        status == TaskStatus.FAILED -> CoralSignal.copy(alpha = 0.45f)
        task.isPaused -> OutlineSubtle
        else -> OutlineSubtle
    }

    PrecisionCard(
        modifier = modifier
            .animateContentSize()
            .clickable(onClick = onEdit),
        borderColor = borderColor,
        containerColor = SurfaceLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top status & time row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StatusBadge(
                    status = status,
                    labelOverride = if (status == TaskStatus.RETRYING && task.attemptCount > 0) {
                        "Retry ${task.attemptCount}/${task.maxRetries}"
                    } else {
                        null
                    },
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (task.repeatDaily) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Repeats daily",
                            tint = SlateTextSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = if (status == TaskStatus.QUEUED && !task.isPaused) {
                            "${TimeUtils.formatDateTimeCompact(task.scheduledTimeMillis)} · ${TimeUtils.formatCountdownCompact(task.scheduledTimeMillis, nowMillis)}"
                        } else {
                            TimeUtils.formatDateTimeCompact(task.scheduledTimeMillis)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (status == TaskStatus.QUEUED && !task.isPaused) ChronoMint else SlateTextSecondary,
                    )
                }
            }

            // Title & Prompt preview
            Column(
                modifier = Modifier.padding(end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = task.mainPrompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Provider + chaining + retries chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProviderPill(provider = provider, modelName = task.modelName)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(0.5.dp, OutlineStrong),
                ) {
                    Text(
                        text = "${task.maxRetries}r",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateTextSecondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
                if (parentTaskTitle != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ElectricIndigoDim,
                        border = BorderStroke(0.5.dp, ElectricIndigo.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                tint = ElectricIndigo,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = parentTaskTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricIndigo,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Error banner if failed
            if (status == TaskStatus.FAILED && !task.lastError.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = CoralSignal.copy(alpha = 0.1f),
                    border = BorderStroke(0.5.dp, CoralSignal.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = task.lastError,
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralSignal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // Quick Actions Row (every icon button keeps natural 48dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(
                    onClick = onRunNow,
                    modifier = Modifier.testTag("task_run_${task.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Bolt,
                        contentDescription = stringResource(R.string.run_now_cd),
                        tint = ChronoMint,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onTogglePause,
                    modifier = Modifier.testTag("task_pause_${task.id}"),
                ) {
                    Icon(
                        imageVector = if (task.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = stringResource(
                            if (task.isPaused) R.string.resume_task_cd else R.string.pause_task_cd
                        ),
                        tint = if (task.isPaused) ChronoMint else SlateTextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onDuplicate,
                    modifier = Modifier.testTag("task_dup_${task.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.duplicate_task_cd),
                        tint = SlateTextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("task_edit_${task.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.edit_task_cd),
                        tint = SlateTextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("task_delete_${task.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.delete_task_cd),
                        tint = CoralSignal.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyScheduleShowcase(
    onUseTemplate: (TaskDraft) -> Unit,
    onNewBlank: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PrecisionCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = OutlineSubtle,
            containerColor = AmoledBlack,
            cornerRadius = 24.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hero_chronoprompt_empty_1798310202642),
                        contentDescription = stringResource(R.string.hero_empty_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, AmoledBlack),
                                    startY = 120f,
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 22.dp, bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Schedule prompts while you sleep",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Arm exact AlarmManager triggers for 01:48 AM quota resets. ChronoPrompt wakes your device, retries HTTP 429/5xx with backoff, and saves Markdown outputs silently in your Vault.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateTextSecondary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onNewBlank,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChronoMint,
                            contentColor = AmoledBlack,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("empty_create_task_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Schedule First Prompt",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        Text(
            text = "QUICK STARTER TEMPLATES",
            style = MaterialTheme.typography.labelMedium,
            color = SlateTextMuted,
            modifier = Modifier.padding(start = 4.dp),
        )

        val templates = remember {
            listOf(
                Triple(
                    "01:48 AM Quota Reset Run",
                    "Runs right after reset · Gemini 2.5 Flash",
                    TaskDraft(
                        title = "01:48 AM Architecture Audit",
                        provider = AiProvider.GEMINI,
                        modelName = "gemini-2.5-flash",
                        systemPrompt = "You are a concise principal systems engineer. Respond in structured Markdown.",
                        mainPrompt = "List the 5 highest-leverage concurrency pitfalls in Android background execution with AlarmManager + WorkManager and give exact fixes.",
                        scheduledTimeMillis = TimeUtils.nextOccurrenceMillis(1, 48),
                        repeatDaily = false,
                        maxRetries = 4,
                    ),
                ),
                Triple(
                    "Morning Executive Digest",
                    "Repeats daily at 06:30 AM",
                    TaskDraft(
                        title = "Morning Deep-Work Briefing",
                        provider = AiProvider.GEMINI,
                        modelName = "gemini-2.5-flash",
                        systemPrompt = "Format as a crisp morning briefing with bullet points and one focus question.",
                        mainPrompt = "Create a focused 3-block deep work checklist for shipping an Android release cleanly today.",
                        scheduledTimeMillis = TimeUtils.nextOccurrenceMillis(6, 30),
                        repeatDaily = true,
                        maxRetries = 3,
                    ),
                ),
                Triple(
                    "Chained Post-Processor",
                    "Use {{prev_output}} from any task",
                    TaskDraft(
                        title = "TL;DR Executive Summary",
                        provider = AiProvider.OPENAI_COMPAT,
                        modelName = "gpt-4o-mini",
                        systemPrompt = "Distill long technical Markdown into a 5-bullet executive summary.",
                        mainPrompt = "Summarize the key action items and risks from the previous output below:\n\n{{prev_output}}",
                        scheduledTimeMillis = TimeUtils.plusHoursMillis(2),
                        repeatDaily = false,
                        maxRetries = 3,
                    ),
                ),
            )
        }

        templates.forEachIndexed { idx, (title, subtitle, draft) ->
            PrecisionCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onUseTemplate(draft) }
                    .testTag("template_card_$idx"),
                borderColor = OutlineSubtle,
                containerColor = SurfaceLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (idx == 2) ElectricIndigoDim else ChronoMintDim,
                    ) {
                        Icon(
                            imageVector = if (idx == 2) Icons.Default.Link else Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (idx == 2) ElectricIndigo else ChronoMint,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = SlateTextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
