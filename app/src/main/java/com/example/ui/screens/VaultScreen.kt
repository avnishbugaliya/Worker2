package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Token
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.OutputEntryEntity
import com.example.data.model.AiProvider
import com.example.ui.components.PrecisionCard
import com.example.ui.components.ProviderPill
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ChronoMint
import com.example.ui.theme.CoralSignal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceLow
import com.example.util.TimeUtils

@Composable
fun VaultScreen(
    outputs: List<OutputEntryEntity>,
    onOpenOutput: (OutputEntryEntity) -> Unit,
    onDeleteOutput: (OutputEntryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }

    val filtered = remember(outputs, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) outputs
        else outputs.filter {
            it.taskTitle.lowercase().contains(q) ||
                it.markdownOutput.lowercase().contains(q) ||
                it.modelName.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
            ) {
                Text(
                    text = "OUTPUT VAULT",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Markdown archive · ${outputs.size} saved ${if (outputs.size == 1) "response" else "responses"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTextSecondary,
                )
            }
        }

        if (outputs.isNotEmpty()) {
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search titles, models, or markdown...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = SlateTextSecondary,
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = SlateTextSecondary,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceBase,
                        unfocusedContainerColor = SurfaceLow,
                        focusedBorderColor = ChronoMint,
                        unfocusedBorderColor = OutlineSubtle,
                        cursorColor = ChronoMint,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .testTag("vault_search_input"),
                )
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty_vault") {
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
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = SlateTextMuted,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = if (outputs.isEmpty()) "Vault is ready for morning" else "No matching outputs",
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateTextSecondary,
                        )
                        Text(
                            text = if (outputs.isEmpty()) {
                                "Completed scheduled responses land here with full Markdown formatting, token counts, latency metrics, and .md / .json export."
                            } else {
                                "Try a different keyword or model name."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextMuted,
                        )
                    }
                }
            }
        } else {
            items(items = filtered, key = { it.id }) { entry ->
                VaultOutputCard(
                    entry = entry,
                    onClick = { onOpenOutput(entry) },
                    onDelete = { onDeleteOutput(entry) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                )
            }
        }
    }
}

@Composable
private fun VaultOutputCard(
    entry: OutputEntryEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val provider = AiProvider.fromName(entry.provider)
    PrecisionCard(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("vault_item_${entry.id}"),
        borderColor = OutlineSubtle,
        containerColor = SurfaceLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = entry.taskTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = TimeUtils.formatFullTimestamp(entry.completedAt),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = SlateTextMuted,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("vault_delete_${entry.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.delete_task_cd),
                        tint = CoralSignal.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Text(
                text = entry.markdownOutput
                    .replace(Regex("[#*`>]+"), "")
                    .trim(),
                style = MaterialTheme.typography.bodySmall,
                color = SlateTextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 10.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProviderPill(provider = provider, modelName = entry.modelName)
                if (entry.totalTokens > 0) {
                    MetricChip(icon = Icons.Outlined.Token, text = "${entry.totalTokens} tok")
                }
                MetricChip(icon = Icons.Outlined.Speed, text = TimeUtils.formatLatency(entry.latencyMs))
            }
        }
    }
}

@Composable
private fun MetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceBase,
        border = BorderStroke(0.5.dp, OutlineSubtle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ChronoMint,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = SlateTextSecondary,
            )
        }
    }
}
