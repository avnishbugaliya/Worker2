package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.OutputEntryEntity
import com.example.data.model.AiProvider
import com.example.ui.components.MarkdownViewer
import com.example.ui.components.PrecisionCard
import com.example.ui.components.ProviderPill
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ChronoMint
import com.example.ui.theme.ChronoMintDim
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineStrong
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceLow
import com.example.util.ExportUtils
import com.example.util.TimeUtils

@Composable
fun OutputDetailScreen(
    entry: OutputEntryEntity,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var showRaw by remember { mutableStateOf(false) }

    val exportMdLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(ExportUtils.toMarkdownDocument(entry).toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onMessage("Exported Markdown (.md)")
            }.onFailure {
                onMessage("Export failed: ${it.message}")
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(ExportUtils.toJsonDocument(entry).toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onMessage("Exported JSON (.json)")
            }.onFailure {
                onMessage("Export failed: ${it.message}")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack),
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("output_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = SlateTextPrimary,
                    )
                }
                Text(
                    text = entry.taskTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = SlateTextPrimary,
                    maxLines = 1,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showRaw = !showRaw },
                    modifier = Modifier.testTag("output_toggle_raw"),
                ) {
                    Icon(
                        imageVector = if (showRaw) Icons.Default.Visibility else Icons.Default.Code,
                        contentDescription = "Toggle raw markdown",
                        tint = if (showRaw) ChronoMint else SlateTextSecondary,
                    )
                }
                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText(entry.taskTitle, entry.markdownOutput))
                        onMessage("Copied Markdown to clipboard")
                    },
                    modifier = Modifier.testTag("output_copy_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.copy_output_cd),
                        tint = ChronoMint,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Telemetry Strip
            item {
                PrecisionCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    borderColor = OutlineSubtle,
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ProviderPill(
                                provider = AiProvider.fromName(entry.provider),
                                modelName = entry.modelName,
                            )
                            Text(
                                text = TimeUtils.formatFullTimestamp(entry.completedAt),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = SlateTextMuted,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatTile("TOKENS", if (entry.totalTokens > 0) "${entry.totalTokens}" else "—", Modifier.weight(1f))
                            StatTile("IN / OUT", if (entry.totalTokens > 0) "${entry.inputTokens}/${entry.outputTokens}" else "—", Modifier.weight(1f))
                            StatTile("LATENCY", TimeUtils.formatLatency(entry.latencyMs), Modifier.weight(1f))
                            StatTile("HTTP", entry.httpStatus.toString(), Modifier.weight(0.7f))
                        }
                    }
                }
            }

            // Export Actions
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            exportMdLauncher.launch(ExportUtils.sanitizeFileName(entry.taskTitle, "md"))
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChronoMintDim,
                            contentColor = ChronoMint,
                        ),
                        border = BorderStroke(1.dp, ChronoMint.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_md_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = stringResource(R.string.export_md_cd),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export .md", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = {
                            exportJsonLauncher.launch(ExportUtils.sanitizeFileName(entry.taskTitle, "json"))
                        },
                        border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_json_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = stringResource(R.string.export_json_cd),
                            tint = ElectricIndigo,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export .json", color = ElectricIndigo, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Markdown body or Raw view
            item {
                PrecisionCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    containerColor = SurfaceLow,
                ) {
                    if (showRaw) {
                        Text(
                            text = entry.markdownOutput,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = MonoFontFamily,
                                lineHeight = 20.sp,
                            ),
                            color = SlateTextPrimary,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        MarkdownViewer(
                            markdown = entry.markdownOutput,
                            modifier = Modifier.padding(16.dp),
                            onCodeCopied = { onMessage("Code block copied") },
                        )
                    }
                }
            }

            // Prompt snapshot
            item {
                PrecisionCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    borderColor = OutlineSubtle,
                    containerColor = SurfaceElevated.copy(alpha = 0.5f),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "EXECUTED PROMPT SNAPSHOT",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTextMuted,
                        )
                        Text(
                            text = entry.promptSnapshot,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = SlateTextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = SurfaceElevated,
        border = BorderStroke(0.5.dp, OutlineStrong),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SlateTextMuted,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = ChronoMint,
                maxLines = 1,
            )
        }
    }
}
