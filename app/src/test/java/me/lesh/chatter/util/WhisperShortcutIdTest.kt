package me.lesh.chatter.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Deleting an account's whisper shortcuts must leave every other account's alone. */
class WhisperShortcutIdTest {
    @Test
    fun anAccountsShortcutsAreToldApartFromThoseOfAnAccountWhoseIdStartsTheSame() {
        val id = whisperShortcutId(owner = "12", person = "7")
        assertTrue(isWhisperShortcut(id, owner = "12"))
        assertFalse(isWhisperShortcut(id, owner = "1"))
        assertTrue(isWhisperShortcut(id))
        assertFalse(isWhisperShortcut(channelShortcutId("forsen")))
    }
}
