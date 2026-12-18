package me.lesh.chatter.service

import me.lesh.chatter.chat.InboxWhisper

/**
 * The whispers a person's notification shows, oldest first: everything from the oldest one not yet
 * read, so the user's answers sit between the whispers they answer, at most [max] of the newest.
 * Empty once all are read. [whispers] are the conversation's, newest first.
 */
internal fun whisperNotificationLines(whispers: List<InboxWhisper>, max: Int = MAX_WHISPER_LINES): List<InboxWhisper> {
    val oldestUnread = whispers.indexOfLast { !it.outgoing && !it.read }
    if (oldestUnread < 0) return emptyList()
    return whispers.take(minOf(oldestUnread + 1, max)).asReversed()
}

private const val MAX_WHISPER_LINES = 6
