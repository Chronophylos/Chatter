package me.lesh.chatter.ui

import me.lesh.chatter.util.INBOX_TAB_MENTIONS
import me.lesh.chatter.util.INBOX_TAB_SAVED
import me.lesh.chatter.util.INBOX_TAB_WHISPERS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DevLinkTest {
    @Test
    fun opensTheChatOrOneOfItsChannels() {
        assertEquals(DevLink.Chat(null), DevLink.parse("chatter-dev://chat"))
        assertEquals(DevLink.Chat("xqc"), DevLink.parse("chatter-dev://chat/XQC"))
        assertEquals(DevLink.ChannelPage("xqc"), DevLink.parse("chatter-dev://channel/xqc/"))
        assertEquals(DevLink.ModActivity("xqc"), DevLink.parse("chatter-dev://mod-activity/XQC"))
        assertNull(DevLink.parse("chatter-dev://mod-activity"))
        assertEquals(DevLink.Chatters("xqc"), DevLink.parse("chatter-dev://chatters/xqc"))
        assertEquals(DevLink.Search("xqc"), DevLink.parse("chatter-dev://search/XQC"))
        assertEquals(DevLink.UnbanRequests("xqc"), DevLink.parse("chatter-dev://unban-requests/xqc"))
    }

    @Test
    fun opensTheInboxOnATab() {
        assertEquals(DevLink.Inbox(INBOX_TAB_MENTIONS), DevLink.parse("chatter-dev://inbox"))
        assertEquals(DevLink.Inbox(INBOX_TAB_WHISPERS), DevLink.parse("chatter-dev://inbox/whispers"))
        assertEquals(DevLink.Inbox(INBOX_TAB_SAVED), DevLink.parse("chatter-dev://inbox/saved"))
    }

    @Test
    fun opensOneWhisperConversation() {
        assertEquals(DevLink.Whisper("xqc"), DevLink.parse("chatter-dev://inbox/whispers/XQC"))
        assertNull(DevLink.parse("chatter-dev://inbox/saved/xqc"))
        assertNull(DevLink.parse("chatter-dev://inbox/whispers/xqc/more"))
    }

    @Test
    fun opensASettingsPageAndThePageWithin() {
        assertEquals(DevLink.Settings(null, null), DevLink.parse("chatter-dev://settings"))
        assertEquals(DevLink.Settings(SettingsPage.Storage, null), DevLink.parse("chatter-dev://settings/storage"))
        assertEquals(
            DevLink.Settings(SettingsPage.Filters, SettingsSubPage.MuteKeywords),
            DevLink.parse("chatter-dev://settings/filters/mute-keywords"),
        )
        assertEquals(DevLink.Settings(null, SettingsSubPage.Log), DevLink.parse("chatter-dev://settings/log?x=1"))
    }

    @Test
    fun aLinkNamingNoScreenOpensNothing() {
        assertNull(DevLink.parse("chatter://login?token=abc"))
        assertNull(DevLink.parse("chatter-dev://"))
        assertNull(DevLink.parse("chatter-dev://settings/nowhere"))
        assertNull(DevLink.parse("chatter-dev://settings/about/storage"))
        assertNull(DevLink.parse("chatter-dev://inbox/drafts"))
        assertNull(DevLink.parse("chatter-dev://chat/a/b"))
    }
}
