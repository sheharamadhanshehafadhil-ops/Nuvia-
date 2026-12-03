package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.local.entity.MessageEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ChatExportHelper {

    fun generateFileName(title: String, isMarkdown: Boolean = true): String {
        val extension = if (isMarkdown) "md" else "txt"
        val cleanTitle = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).trim('_')
        val safeTitle = if (cleanTitle.isBlank()) "chat_session" else cleanTitle
        val dateSuffix = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        return "Nuvia_${safeTitle}_$dateSuffix.$extension"
    }

    fun formatAsPlainText(
        title: String,
        messages: List<MessageEntity>,
        languageName: String
    ): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        val sb = StringBuilder()
        sb.append("=========================================\n")
        sb.append("   NUVIA AI - CHAT SESSION TRANSCRIPT   \n")
        sb.append("=========================================\n")
        sb.append("Session Title : $title\n")
        sb.append("Export Date   : ${sdf.format(Date())}\n")
        sb.append("Language      : $languageName\n")
        sb.append("Total Messages: ${messages.size}\n")
        sb.append("=========================================\n\n")

        if (messages.isEmpty()) {
            sb.append("(No messages recorded in this conversation)\n")
            return sb.toString()
        }

        messages.forEachIndexed { index, msg ->
            val senderLabel = if (msg.sender == "user") "👤 YOU (User)" else "✨ NUVIA AI"
            val time = sdf.format(Date(msg.timestamp))
            sb.append("[$time] $senderLabel:\n")
            if (!msg.attachmentName.isNullOrBlank()) {
                sb.append("[Attachment: ${msg.attachmentName} (${msg.attachmentType ?: "File"})]\n")
            }
            sb.append("${msg.content}\n")
            sb.append("-----------------------------------------\n\n")
        }

        sb.append("-- End of Exported NUVIA AI Transcript --\n")
        return sb.toString()
    }

    fun formatAsMarkdown(
        title: String,
        messages: List<MessageEntity>,
        languageName: String
    ): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val sb = StringBuilder()
        sb.append("# 🤖 $title\n\n")
        sb.append("> **Exported from NUVIA AI**  \n")
        sb.append("> **Date:** ${sdf.format(Date())}  \n")
        sb.append("> **Language:** $languageName  \n")
        sb.append("> **Messages Count:** ${messages.size}\n\n")
        sb.append("---\n\n")

        if (messages.isEmpty()) {
            sb.append("*No messages recorded in this conversation.*\n")
            return sb.toString()
        }

        messages.forEach { msg ->
            val time = SimpleDateFormat("h:mm a, MMM d", Locale.getDefault()).format(Date(msg.timestamp))
            if (msg.sender == "user") {
                sb.append("### 👤 User `[$time]`\n\n")
            } else {
                sb.append("### ✨ NUVIA AI `[$time]`\n\n")
            }

            if (!msg.attachmentName.isNullOrBlank()) {
                sb.append("📎 *Attached ${msg.attachmentType ?: "file"}: ${msg.attachmentName}*\n\n")
            }

            sb.append("${msg.content.trim()}\n\n")
            sb.append("---\n\n")
        }

        return sb.toString()
    }

    fun createShareIntent(title: String, content: String): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "NUVIA AI Chat: $title")
            putExtra(Intent.EXTRA_TEXT, content)
        }
    }

    fun writeContentToUri(context: Context, uri: Uri, content: String): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(content.toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
