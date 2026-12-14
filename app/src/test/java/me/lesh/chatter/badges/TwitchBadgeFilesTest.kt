package me.lesh.chatter.badges

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.UUID
import kotlin.random.Random

/** Twitch's badge lists kept between app starts. */
class TwitchBadgeFilesTest {
    @get:Rule val folder = TemporaryFolder()

    private fun files() = TwitchBadgeFiles(folder.root.resolve("twitch-badges"))

    private val onCdn = Badge("https://static-cdn.jtvnw.net/badges/v1/5d9f2208-5dd8-11e7-8513-2ff4adfae661/2", "Subscriber", BadgeProvider.Twitch, "subscriber")
    private val elsewhere = Badge("https://static-cdn.jtvnw.net/badges/v2/other/3", "Odd\tsize", BadgeProvider.Twitch, "bits")

    @Test
    fun aListComesBackAsItWasWritten() {
        val files = files()
        files.write("71092938", mapOf("subscriber/0" to onCdn, "bits/100" to elsewhere), loadedAt = 1_789_992_000_000L)

        val read = files.read("71092938")!!
        assertEquals(1_789_992_000_000L, read.loadedAt)
        assertEquals(onCdn, read.badges["subscriber/0"])
        // A tab in a title would break the line apart.
        assertEquals(elsewhere.copy(title = "Odd size"), read.badges["bits/100"])
    }

    @Test
    fun onlyTheIdOfAPictureOnTwitchsCdnIsWritten() {
        val text = TwitchBadgeFiles.encode(mapOf("subscriber/0" to onCdn), loadedAt = 1)
        assertFalse(text.contains("https://"))
        assertTrue(text.contains("\t5d9f2208-5dd8-11e7-8513-2ff4adfae661\n"))
    }

    @Test
    fun aPictureFromAnUntrustedHostIsDropped() {
        val read = TwitchBadgeFiles.decode("1\n5\nsubscriber\t0\tSub\thttps://example.com/badge.png\nvip\t1\tVIP\tabc-1\n")!!
        assertEquals(setOf("vip/1"), read.badges.keys)
        assertEquals("https://static-cdn.jtvnw.net/badges/v1/abc-1/2", read.badges["vip/1"]?.url)
    }

    @Test
    fun aMissingForeignOrBrokenFileIsNoList() {
        val files = files()
        assertNull(files.read("123"))
        assertNull("another format", TwitchBadgeFiles.decode("0\n5\nvip\t1\tVIP\tabc\n"))
        assertNull("no time", TwitchBadgeFiles.decode("1\nvip\t1\tVIP\tabc\n"))
        folder.root.resolve("twitch-badges").mkdirs()
        folder.root.resolve("twitch-badges/123.tsv.gz").writeText("no gzip")
        assertNull(files.read("123"))
    }

    @Test
    fun onlyChannelIdsAndTheGlobalListBecomeFiles() {
        val files = files()
        files.write("../escape", mapOf("subscriber/0" to onCdn), loadedAt = 1)
        assertFalse(folder.root.resolve("escape.tsv.gz").exists())
        assertNull(files.read("../escape"))
    }

    @Test
    fun theChannelsWrittenLongestAgoGoFirstButTheGlobalListStays() {
        val files = files()
        val dir = folder.root.resolve("twitch-badges")
        files.write(TwitchBadgeFiles.GLOBAL, mapOf("subscriber/0" to onCdn), loadedAt = 1)
        dir.resolve("global.tsv.gz").setLastModified(1_000L)
        repeat(TwitchBadgeFiles.MAX_CHANNELS) { i ->
            files.write("$i", mapOf("subscriber/0" to onCdn), loadedAt = 1)
            dir.resolve("$i.tsv.gz").setLastModified(1_000_000L + i * 1_000L)
        }

        files.write("999", mapOf("subscriber/0" to onCdn), loadedAt = 1)

        assertNull("the oldest channel went", files.read("0"))
        assertTrue(files.read("1") != null)
        assertTrue(files.read("999") != null)
        assertTrue(files.read(TwitchBadgeFiles.GLOBAL) != null)
    }

    @Test
    fun clearingTheCacheTakesEveryList() {
        val files = files()
        files.write(TwitchBadgeFiles.GLOBAL, mapOf("subscriber/0" to onCdn), loadedAt = 1)
        files.write("1", mapOf("subscriber/0" to onCdn), loadedAt = 1)
        assertTrue(files.size() > 0)

        files.delete("1")
        assertNull(files.read("1"))
        files.clear()
        assertEquals(0L, files.size())
        assertNull(files.read(TwitchBadgeFiles.GLOBAL))
    }

    /**
     * As many badges as Twitch's global list (509 sets, 639 versions in December 2026; the real one
     * takes 23 kB) and a channel with many sub and bits badges.
     */
    @Test
    fun theListsStaySmall() {
        val files = files()
        val random = Random(7)
        fun badges(count: Int, sets: List<String>) = (0 until count).associate { i ->
            val set = sets[i % sets.size]
            val uuid = UUID(random.nextLong(), random.nextLong())
            "$set/$i" to Badge("https://static-cdn.jtvnw.net/badges/v1/$uuid/2", "${set.replaceFirstChar { it.uppercase() }} $i", BadgeProvider.Twitch, set)
        }
        val globalSets = (0 until 509).map { "set-name-$it" }
        files.write(TwitchBadgeFiles.GLOBAL, badges(639, globalSets), loadedAt = 1_789_992_000_000L)
        val global = files.size()
        files.write("71092938", badges(45, listOf("subscriber", "bits")), loadedAt = 1_789_992_000_000L)
        val channel = files.size() - global

        assertTrue("the global list took $global bytes", global < 28_000)
        assertTrue("a channel's list took $channel bytes", channel < 2_000)
    }
}
