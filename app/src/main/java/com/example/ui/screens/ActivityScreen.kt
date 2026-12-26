package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ExecutionLogEntity
import com.example.data.model.TaskStatus
import com.example.ui.components.PrecisionCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusColor
import com.example.ui.theme.AmberQuartz
import com.example.ui.theme.AmberQuartzDim
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ChronoMint
import com.example.ui.theme.ChronoMintDim
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceLow
import com.example.util.PermissionHealth
import com.example.util.TimeUtils

@Composable
fun ActivityScreen(
    logs: List<ExecutionLogEntity>,
    permissionHealth: PermissionHealth,
    onOpenPermissions: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "ACTIVITY LOG",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Real-time wake, retry & execution trace",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary,
                    )
                }
                if (logs.isNotEmpty()) {
                    IconButton(
                        onClick = onClearLogs,
                        modifier = Modifier.testTag("clear_logs_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = stringResource(R.string.clear_logs_cd),
                            tint = SlateTextSecondary,
                        )
                    }
                }
            }
        }

        // Compact Autonomous Permissions Readiness Card
        item(key = "permissions_summary") {
            val allOk = permissionHealth.allCoreGranted
            PrecisionCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .clickable(onClick = onOpenPermissions)
                    .testTag("activity_permissions_card"),
                borderColor = if (allOk) ChronoMint.copy(alpha = 0.25f) else AmberQuartz.copy(alpha = 0.45f),
                containerColor = if (allOk) SurfaceLow else AmberQuartzDim.copy(alpha = 0.35f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (allOk) ChronoMintDim else AmberQuartzDim,
                    ) {
                        Icon(
                            imageVector = if (allOk) Icons.Default.CheckCircle else Icons.Default.BatteryAlert,
                            contentDescription = null,
                            tint = if (allOk) ChronoMint else AmberQuartz,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (allOk) "Doze & Alarm Readiness: Verified" else "Action Needed: ${permissionHealth.grantedCount}/3 Permissions",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MiniPermDot("Alarm", permissionHealth.exactAlarmGranted, Icons.Default.Schedule)
                            MiniPermDot("Notif", permissionHealth.notificationsGranted, Icons.Default.NotificationsActive)
                            MiniPermDot("Battery", permissionHealth.batteryOptimizationIgnored, Icons.Default.BatteryAlert)
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.permissions_cd),
                        tint = SlateTextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (logs.isEmpty()) {
            item(key = "empty_logs") {
                PrecisionCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Terminal,
                            contentDescription = null,
                            tint = SlateTextMuted,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = "No execution events yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateTextSecondary,
                        )
                        Text(
                            text = "Schedule a prompt or tap Run Now to watch live transitions: Queued → Waking Up → Running → Retrying → Completed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextMuted,
                        )
                    }
                }
            }
        } else {
            items(items = logs, key = { it.id }) { log ->
                LogTimelineCard(
                    log = log,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                )
            }
        }
    }
}

@Composable
private fun MiniPermDot(
    label: String,
    granted: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    val color = if (granted) ChronoMint else AmberQuartz
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}

@Composable
private fun LogTimelineCard(
    log: ExecutionLogEntity,
    modifier: Modifier = Modifier,
) {
    val status = TaskStatus.fromName(log.status)
    val accent = statusColor(status)
    PrecisionCard(
        modifier = modifier,
        borderColor = OutlineSubtle,
        containerColor = SurfaceLow,
        cornerRadius = 14.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(8.dp)
                    .background(accent, CircleShape)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = log.taskTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = TimeUtils.formatLogTimestamp(log.timestamp),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = SlateTextMuted,
                    )
                }

                Text(
                    text = log.message,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = SlateTextSecondary,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusBadge(status = status)
                    if (log.httpCode != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(0.5.dp, accent.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = "HTTP ${log.httpCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (log.retryDelayMs != null && log.retryDelayMs > 0L) {
                        Text(
                            text = "backoff ${(log.retryDelayMs / 1000L).coerceAtLeast(1L)}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberQuartz,
                        )
                    }
                }
            }
        }
    }
}
