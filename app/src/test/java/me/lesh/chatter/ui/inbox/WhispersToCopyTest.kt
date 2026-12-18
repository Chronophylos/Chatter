package me.lesh.chatter.ui.inbox

import me.lesh.chatter.chat.InboxWhisper
import org.junit.Assert.assertEquals
import org.junit.Test

class WhispersToCopyTest {
    private fun whisper(id: String, text: String, timestamp: Long, outgoing: Boolean = false) =
        InboxWhisper(id = id, login = "them", displayName = "Them", text = text, timestamp = timestamp, outgoing = outgoing)

    private fun copy(vararg whispers: InboxWhisper) =
        whispersToCopy(whispers.toList(), nameOf = { if (it.outgoing) "Me" else "Them" }, timeOf = { "t$it" })

    @Test
    fun copiesOneWhisperAsItsTextAlone() {
        assertEquals("hello there", copy(whisper("a", "hello there", 1)))
    }

    @Test
    fun copiesSeveralAsLinesWithWhenAndWhoOldestFirst() {
        // The conversation hands them over newest first.
        val copied = copy(
            whisper("c", "see you", 3),
            whisper("b", "hi", 2, outgoing = true),
            whisper("a", "hello", 1),
        )
        assertEquals("[t1] Them: hello\n[t2] Me: hi\n[t3] Them: see you", copied)
    }
}
