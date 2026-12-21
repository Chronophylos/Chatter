package me.lesh.chatter.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NotificationIdentityTest {
    @Test
    fun mentionTagsDistinguishChannelsWhoseHashesCollide() {
        assertEquals("aaan".hashCode(), "aac0".hashCode())
        assertNotEquals(ChatNotifier.mentionTag("aaan"), ChatNotifier.mentionTag("aac0"))
    }

    @Test
    fun contentUrisDistinguishChannelsMessagesAndWhispers() {
        assertNotEquals(
            ChatNotifier.contentUriText("channel", "aaan"),
            ChatNotifier.contentUriText("channel", "aac0"),
        )
        assertNotEquals(
            ChatNotifier.contentUriText("channel", "forsen", "first"),
            ChatNotifier.contentUriText("channel", "forsen", "second"),
        )
        assertNotEquals(
            ChatNotifier.contentUriText("whisper", "aaan"),
            ChatNotifier.contentUriText("whisper", "aac0"),
        )
        assertNotEquals(
            ChatNotifier.contentUriText("channel", "forsen"),
            ChatNotifier.contentUriText("whisper", "forsen"),
        )
    }

    @Test
    fun contentUrisAreStableAndKeepNullAndEncodedTextDistinct() {
        val uri = ChatNotifier.contentUriText("channel", "name/with slash", "message?")
        assertEquals(uri, ChatNotifier.contentUriText("channel", "name/with slash", "message?"))
        assertNotEquals(uri, ChatNotifier.contentUriText("channel", "name", "with slash/message?"))
        assertNotEquals(
            ChatNotifier.contentUriText("channel", null),
            ChatNotifier.contentUriText("channel", ""),
        )
        assertNotEquals(
            ChatNotifier.contentUriText("channel", "forsen", null),
            ChatNotifier.contentUriText("channel", "forsen", ""),
        )
    }
}
