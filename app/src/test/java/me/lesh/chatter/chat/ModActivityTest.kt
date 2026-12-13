package me.lesh.chatter.chat

import me.lesh.chatter.eventsub.ModAction
import me.lesh.chatter.eventsub.ModTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModActivityTest {
    private var now = 1_000L
    private val activity = ModActivity(now = { now })
    private val spammer = ModTarget("spammer", "Spammer")

    @Test
    fun listsTheNewestFirst() {
        activity.record("xqc", "ModA", ModAction.Ban(spammer, "spam"))
        now = 2_000L
        activity.record("xqc", "ModB", ModAction.Unban(spammer))

        val entries = activity.entries.value.getValue("xqc")
        assertEquals(listOf("ModB", "ModA"), entries.map { it.moderator })
        assertEquals(listOf(2_000L, 1_000L), entries.map { it.at })
    }

    @Test
    fun dropsTheOldestOnceAChannelIsFull() {
        repeat(ModActivity.MAX_PER_CHANNEL + 5) { activity.record("xqc", "Mod$it", ModAction.Clear) }

        val entries = activity.entries.value.getValue("xqc")
        assertEquals(ModActivity.MAX_PER_CHANNEL, entries.size)
        assertEquals("Mod${ModActivity.MAX_PER_CHANNEL + 4}", entries.first().moderator)
        assertEquals("Mod5", entries.last().moderator)
    }

    @Test
    fun keepsOnlyChannelsStillModerated() {
        activity.record("xqc", "ModA", ModAction.Clear)
        activity.record("forsen", "ModA", ModAction.Clear)

        activity.keepOnly(setOf("forsen"))
        assertEquals(setOf("forsen"), activity.entries.value.keys)

        activity.forget("forsen")
        assertTrue(activity.entries.value.isEmpty())
    }
}
