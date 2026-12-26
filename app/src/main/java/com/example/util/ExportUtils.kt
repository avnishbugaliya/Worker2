package com.example.util

import com.example.data.local.OutputEntryEntity
import org.json.JSONObject

object ExportUtils {
    fun sanitizeFileName(title: String, extension: String): String {
        val clean = title
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "chronoprompt_output" }
        return "${clean}_${System.currentTimeMillis() / 1000L}.$extension"
    }

    fun toMarkdownDocument(entry: OutputEntryEntity): String = buildString {
        appendLine("# ${entry.taskTitle}")
        appendLine()
        appendLine("- **Provider:** ${entry.provider}")
        appendLine("- **Model:** `${entry.modelName}`")
        appendLine("- **Completed:** ${TimeUtils.formatFullTimestamp(entry.completedAt)}")
        appendLine("- **Tokens:** ${entry.totalTokens} (in: ${entry.inputTokens}, out: ${entry.outputTokens})")
        appendLine("- **Latency:** ${TimeUtils.formatLatency(entry.latencyMs)}")
        appendLine("- **HTTP Status:** ${entry.httpStatus}")
        appendLine()
        appendLine("---")
        appendLine()
        appendLine(entry.markdownOutput)
    }

    fun toJsonDocument(entry: OutputEntryEntity): String {
        val json = JSONObject().apply {
            put("id", entry.id)
            put("taskId", entry.taskId)
            put("title", entry.taskTitle)
            put("provider", entry.provider)
            put("model", entry.modelName)
            put("systemPrompt", entry.systemPromptSnapshot)
            put("prompt", entry.promptSnapshot)
            put("outputMarkdown", entry.markdownOutput)
            put(
                "usage",
                JSONObject().apply {
                    put("inputTokens", entry.inputTokens)
                    put("outputTokens", entry.outputTokens)
                    put("totalTokens", entry.totalTokens)
                },
            )
            put("latencyMs", entry.latencyMs)
            put("httpStatus", entry.httpStatus)
            put("completedAtMillis", entry.completedAt)
            put("completedAtFormatted", TimeUtils.formatFullTimestamp(entry.completedAt))
        }
        return json.toString(2)
    }
}
