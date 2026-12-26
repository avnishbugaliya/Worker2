package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.PrecisionCard
import com.example.ui.theme.AmberQuartz
import com.example.ui.theme.AmberQuartzDim
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ChronoMint
import com.example.ui.theme.ChronoMintDim
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ElectricIndigoDim
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SurfaceLow
import com.example.util.PermissionHealth
import com.example.util.PermissionUtils

@Composable
fun PermissionsChecklistScreen(
    health: PermissionHealth,
    onRefresh: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onDone() }

    val context = LocalContext.current
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        onRefresh()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onDone,
                modifier = Modifier.testTag("permissions_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back_cd),
                    tint = SlateTextPrimary,
                )
            }
            Text(
                text = "Autonomous Execution Setup",
                style = MaterialTheme.typography.titleLarge,
                color = SlateTextPrimary,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Text(
                    text = "Grant these permissions so ChronoPrompt fires right at 01:48 AM even while the screen is off and Android Doze is active.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateTextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(bottom = 4.dp),
                )
            }

            item {
                PermissionRowCard(
                    icon = Icons.Default.Schedule,
                    title = "Exact Alarms (SCHEDULE_EXACT_ALARM)",
                    description = "Required for AlarmManager.setExactAndAllowWhileIdle so tasks fire to the exact second after quota resets.",
                    granted = health.exactAlarmGranted,
                    actionLabel = "Allow Exact Alarms",
                    onAction = { PermissionUtils.openExactAlarmSettings(context) },
                    testTag = "perm_exact_alarm_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                )
            }

            item {
                PermissionRowCard(
                    icon = Icons.Default.NotificationsActive,
                    title = "Notifications (POST_NOTIFICATIONS)",
                    description = "Delivers silent ongoing status during foreground runs and a quiet morning summary when responses land in the Vault.",
                    granted = health.notificationsGranted,
                    actionLabel = "Allow Notifications",
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            PermissionUtils.openNotificationSettings(context)
                        }
                    },
                    testTag = "perm_notifications_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                )
            }

            item {
                PermissionRowCard(
                    icon = Icons.Default.BatteryChargingFull,
                    title = "Ignore Battery Optimizations",
                    description = "Prevents Android Doze and aggressive OEM task killers from terminating overnight API calls or HTTP 429 retry sleeps.",
                    granted = health.batteryOptimizationIgnored,
                    actionLabel = "Set Unrestricted",
                    onAction = { PermissionUtils.openBatteryOptimizationSettings(context) },
                    testTag = "perm_battery_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                )
            }

            item {
                PrecisionCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    borderColor = ElectricIndigo.copy(alpha = 0.35f),
                    containerColor = ElectricIndigoDim.copy(alpha = 0.35f),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Memory,
                                contentDescription = null,
                                tint = ElectricIndigo,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = if (health.isAggressiveOem) {
                                    "Detected ${health.manufacturer}: Enable Autostart"
                                } else {
                                    "OEM / MIUI / HyperOS Autostart Tip"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = SlateTextPrimary,
                            )
                        }
                        Text(
                            text = "On Xiaomi, Redmi, POCO, Oppo, Vivo, or OnePlus devices, also enable Autostart and lock ChronoPrompt in Recents (or set Battery Saver → No restrictions) so the wake receiver is never frozen overnight.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary,
                        )
                        OutlinedButton(
                            onClick = { PermissionUtils.openOemAutostartSettings(context) },
                            border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("perm_oem_autostart_button"),
                        ) {
                            Text(
                                text = "Open Autostart / App Info",
                                color = ElectricIndigo,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        onRefresh()
                        onDone()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChronoMint,
                        contentColor = AmoledBlack,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .height(50.dp)
                        .testTag("permissions_done_button"),
                ) {
                    Text(
                        text = if (health.allCoreGranted) "All Set — Return to Schedule" else "Continue to Schedule",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionRowCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    PrecisionCard(
        modifier = modifier,
        borderColor = if (granted) ChronoMint.copy(alpha = 0.3f) else AmberQuartz.copy(alpha = 0.35f),
        containerColor = SurfaceLow,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (granted) ChronoMintDim else AmberQuartzDim,
                ) {
                    Icon(
                        imageVector = if (granted) Icons.Default.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (granted) ChronoMint else AmberQuartz,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateTextPrimary,
                    )
                    Text(
                        text = if (granted) "GRANTED" else "ACTION REQUIRED",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (granted) ChronoMint else AmberQuartz,
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = SlateTextSecondary,
            )
            if (!granted) {
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberQuartz,
                        contentColor = AmoledBlack,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag(testTag),
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ChronoMintDim.copy(alpha = 0.5f),
                    border = BorderStroke(0.5.dp, OutlineSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = ChronoMint,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Verified ready for overnight Doze wake-up",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChronoMint,
                        )
                    }
                }
            }
        }
    }
}
