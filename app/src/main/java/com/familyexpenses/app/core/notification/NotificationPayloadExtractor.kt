package com.familyexpenses.app.core.notification

import android.app.Notification
import androidx.core.app.NotificationCompat

data class ExtractedNotificationPayload(
    val title: String?,
    val text: String?,
)

object NotificationPayloadExtractor {

    private val WHITESPACE_COLLAPSE = Regex("""\s+""")

    fun isGroupSummary(notification: Notification): Boolean =
        (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0

    fun extract(notification: Notification): ExtractedNotificationPayload {
        val extras = notification.extras

        val titleBig = extras?.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim()?.takeIf { it.isNotBlank() }
        val baseTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()?.takeIf { it.isNotBlank() }
        val title = resolveTitle(titleBig, baseTitle)

        val segments = mutableListOf<String>()
        val normalizedSegments = mutableListOf<String>()

        fun addSegment(raw: CharSequence?) {
            val trimmed = raw?.toString()?.trim()?.takeIf { it.isNotBlank() } ?: return
            val normalized = normalizeForDedup(trimmed)
            if (normalized.isEmpty()) return
            if (normalizedSegments.any { it.contains(normalized) }) return
            segments += trimmed
            normalizedSegments += normalized
        }

        if (extras != null) {
            addSegment(extras.getCharSequence(Notification.EXTRA_BIG_TEXT))
            addSegment(extras.getCharSequence(Notification.EXTRA_TEXT))
            extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { line ->
                addSegment(line)
            }
        }

        val messagingMessages = runCatching {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)?.messages
        }.getOrNull()
        messagingMessages?.forEach { message ->
            addSegment(message.text)
        }

        if (segments.isEmpty()) {
            addSegment(notification.tickerText)
        }

        val text = segments.takeIf { it.isNotEmpty() }?.joinToString("\n")
        return ExtractedNotificationPayload(title = title, text = text)
    }

    private fun resolveTitle(titleBig: String?, baseTitle: String?): String? = when {
        titleBig == null -> baseTitle
        baseTitle == null -> titleBig
        else -> {
            val normBig = normalizeForDedup(titleBig)
            val normBase = normalizeForDedup(baseTitle)
            when {
                normBig.contains(normBase) -> titleBig
                normBase.contains(normBig) -> baseTitle
                else -> "$titleBig\n$baseTitle"
            }
        }
    }

    private fun normalizeForDedup(value: String): String =
        value.replace(WHITESPACE_COLLAPSE, " ").trim().lowercase()
}
