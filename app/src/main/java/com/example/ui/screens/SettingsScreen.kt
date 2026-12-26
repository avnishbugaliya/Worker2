package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AiProvider
import com.example.data.network.ConnectionTestResult
import com.example.data.prefs.ApiSettings
import com.example.ui.components.PrecisionCard
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ChronoMint
import com.example.ui.theme.ChronoMintDim
import com.example.ui.theme.CoralSignal
import com.example.ui.theme.CoralSignalDim
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ElectricIndigoDim
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceLow
import com.example.util.PermissionHealth
import com.example.util.TimeUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: ApiSettings,
    permissionHealth: PermissionHealth,
    isTestingConnection: Boolean,
    connectionTestResult: ConnectionTestResult?,
    onSaveProvider: (AiProvider, String, String, String) -> Unit,
    onSaveEngine: (Int, Boolean, Int) -> Unit,
    onTestConnection: (AiProvider, String, String) -> Unit,
    onClearConnectionResult: () -> Unit,
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedProvider by remember { mutableStateOf(settings.lastSelectedProvider) }
    var apiKey by remember(selectedProvider, settings) {
        mutableStateOf(settings.apiKeyFor(selectedProvider))
    }
    var baseUrl by remember(selectedProvider, settings) {
        mutableStateOf(settings.baseUrlFor(selectedProvider))
    }
    var defaultModel by remember(selectedProvider, settings) {
        mutableStateOf(settings.defaultModelFor(selectedProvider))
    }
    var showKey by remember { mutableStateOf(false) }

    var defaultMaxRetries by remember(settings.defaultMaxRetries) {
        mutableIntStateOf(settings.defaultMaxRetries)
    }
    var silentNotif by remember(settings.silentMorningNotification) {
        mutableStateOf(settings.silentMorningNotification)
    }
    var wakeLockMinutes by remember(settings.wakeLockTimeoutMinutes) {
        mutableIntStateOf(settings.wakeLockTimeoutMinutes)
    }

    LaunchedEffect(selectedProvider) {
        onClearConnectionResult()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = SurfaceBase,
        unfocusedContainerColor = SurfaceLow,
        focusedBorderColor = ChronoMint,
        unfocusedBorderColor = OutlineSubtle,
        cursorColor = ChronoMint,
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
            ) {
                Text(
                    text = "API & ENGINE",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = SlateTextPrimary,
                )
                Text(
                    text = "Encrypted on-device via Android Keystore AES-256-GCM",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTextSecondary,
                )
            }
        }

        // Provider Credentials Card
        item(key = "provider_card") {
            PrecisionCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AiProvider.entries.forEach { item ->
                            val selected = selectedProvider == item
                            val accent = if (item == AiProvider.GEMINI) ChronoMint else ElectricIndigo
                            val bg = if (item == AiProvider.GEMINI) ChronoMintDim else ElectricIndigoDim
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { selectedProvider = item }
                                    .testTag("settings_provider_${item.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) bg else SurfaceBase,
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
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key (${selectedProvider.shortLabel})") },
                        placeholder = {
                            Text(
                                if (selectedProvider == AiProvider.GEMINI) "AIza..." else "sk-..."
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                tint = ChronoMint,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showKey = !showKey },
                                modifier = Modifier.testTag("settings_toggle_key_visibility"),
                            ) {
                                Icon(
                                    imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = stringResource(R.string.toggle_key_visibility_cd),
                                    tint = SlateTextSecondary,
                                )
                            }
                        },
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_api_key_input"),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = ChronoMint,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Stored locally encrypted in DataStore; excluded from cloud backup.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTextMuted,
                        )
                    }

                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Base URL Override") },
                        placeholder = { Text(selectedProvider.defaultBaseUrl) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_base_url_input"),
                    )

                    if (selectedProvider == AiProvider.OPENAI_COMPAT) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                "OpenAI" to "https://api.openai.com/v1/",
                                "OpenRouter" to "https://openrouter.ai/api/v1/",
                                "Groq" to "https://api.groq.com/openai/v1/",
                                "Ollama LAN" to "http://192.168.1.10:11434/v1/",
                            ).forEach { (label, url) ->
                                FilterChip(
                                    selected = baseUrl == url,
                                    onClick = { baseUrl = url },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricIndigoDim,
                                        selectedLabelColor = ElectricIndigo,
                                        containerColor = SurfaceBase,
                                        labelColor = SlateTextSecondary,
                                    ),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = defaultModel,
                        onValueChange = { defaultModel = it },
                        label = { Text("Default Model") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_model_input"),
                    )

                    // Save & Test Connection buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                onTestConnection(selectedProvider, apiKey, baseUrl)
                            },
                            enabled = !isTestingConnection,
                            border = BorderStroke(1.dp, ChronoMint.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_test_connection_button"),
                        ) {
                            if (isTestingConnection) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = ChronoMint,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Testing…", color = ChronoMint, style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.NetworkCheck,
                                    contentDescription = null,
                                    tint = ChronoMint,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test", color = ChronoMint, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Button(
                            onClick = {
                                onSaveProvider(selectedProvider, apiKey, baseUrl, defaultModel)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChronoMint,
                                contentColor = AmoledBlack,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_save_button"),
                        ) {
                            Text("Save Securely", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    // Test connection result banner
                    if (connectionTestResult != null) {
                        val ok = connectionTestResult.success
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (ok) ChronoMintDim else CoralSignalDim,
                            border = BorderStroke(
                                1.dp,
                                (if (ok) ChronoMint else CoralSignal).copy(alpha = 0.4f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (ok) ChronoMint else CoralSignal,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = connectionTestResult.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (ok) ChronoMint else CoralSignal,
                                    )
                                    Text(
                                        text = "Latency: ${TimeUtils.formatLatency(connectionTestResult.latencyMs)}" +
                                            (connectionTestResult.httpStatus?.let { " · HTTP $it" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateTextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Execution Engine Card
        item(key = "engine_card") {
            PrecisionCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "EXECUTION ENGINE",
                        style = MaterialTheme.typography.labelMedium,
                        color = ChronoMint,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Silent Morning Summary",
                                style = MaterialTheme.typography.titleMedium,
                                color = SlateTextPrimary,
                            )
                            Text(
                                text = "No sound or vibration when overnight tasks finish",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextSecondary,
                            )
                        }
                        Switch(
                            checked = silentNotif,
                            onCheckedChange = {
                                silentNotif = it
                                onSaveEngine(defaultMaxRetries, it, wakeLockMinutes)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AmoledBlack,
                                checkedTrackColor = ChronoMint,
                            ),
                            modifier = Modifier.testTag("settings_silent_notif_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Default Max Retries",
                                style = MaterialTheme.typography.titleMedium,
                                color = SlateTextPrimary,
                            )
                            Text(
                                text = "Applied on HTTP 429 & 5xx errors",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextSecondary,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    defaultMaxRetries = (defaultMaxRetries - 1).coerceAtLeast(0)
                                    onSaveEngine(defaultMaxRetries, silentNotif, wakeLockMinutes)
                                },
                            ) {
                                Icon(Icons.Default.Remove, "Decrease default retries", tint = SlateTextSecondary)
                            }
                            Text(
                                text = defaultMaxRetries.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = ChronoMint,
                            )
                            IconButton(
                                onClick = {
                                    defaultMaxRetries = (defaultMaxRetries + 1).coerceAtMost(6)
                                    onSaveEngine(defaultMaxRetries, silentNotif, wakeLockMinutes)
                                },
                            ) {
                                Icon(Icons.Default.Add, "Increase default retries", tint = ChronoMint)
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Partial WakeLock Timeout",
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateTextPrimary,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 5, 8, 10).forEach { min ->
                                FilterChip(
                                    selected = wakeLockMinutes == min,
                                    onClick = {
                                        wakeLockMinutes = min
                                        onSaveEngine(defaultMaxRetries, silentNotif, min)
                                    },
                                    label = { Text("${min}m", style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ChronoMintDim,
                                        selectedLabelColor = ChronoMint,
                                        containerColor = SurfaceBase,
                                        labelColor = SlateTextSecondary,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Permissions Shortcut Card
        item(key = "perms_shortcut") {
            PrecisionCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .clickable(onClick = onOpenPermissions)
                    .testTag("settings_open_permissions_card"),
                borderColor = OutlineSubtle,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (permissionHealth.allCoreGranted) ChronoMint else ElectricIndigo,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Doze & Alarm Permissions Checklist",
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateTextPrimary,
                        )
                        Text(
                            text = "${permissionHealth.grantedCount}/3 core permissions granted",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.permissions_cd),
                        tint = SlateTextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
