package me.lesh.chatter.ui.chat

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.em
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class RunPerWordTest {
    /** Every place a size span starts or ends, where StaticLayout ends a run. */
    private fun AnnotatedString.runEnds(): Set<Int> =
        spanStyles.filter { it.item.fontSize == 1.em }.flatMap { listOf(it.start, it.end) }.filter { it in 1 until length }.toSet()

    @Test
    fun `a run ends after every space from the tall picture on`() {
        val text = AnnotatedString("ab E cd ef gh")
        val split = text.withRunPerWord(from = 3, pictures = listOf(3..3))
        assertEquals(setOf(3, 5, 8, 11), split.runEnds())
        assertEquals(text.text, split.text)
    }

    @Test
    fun `nothing before the tall picture is split`() {
        val split = AnnotatedString("one two three E four").withRunPerWord(from = 14, pictures = listOf(14..14))
        assertEquals(setOf(14, 16), split.runEnds())
    }

    @Test
    fun `a title with spaces stays in one run`() {
        // "1-Year Subscriber" stands in for a badge, so neither its space nor its hyphen ends a run.
        val text = AnnotatedString("1-Year Subscriber name: hi there")
        val split = text.withRunPerWord(from = 0, pictures = listOf(0..16))
        assertEquals(setOf(18, 24, 27), split.runEnds())
    }

    @Test
    fun `a run ends after a slash or a hyphen`() {
        val split = AnnotatedString("E https://a.b/c well-known").withRunPerWord(from = 0, pictures = listOf(0..0))
        assertEquals(setOf(2, 9, 10, 14, 16, 21), split.runEnds())
    }

    @Test
    fun `spaces in a row end one run`() {
        val split = AnnotatedString("E   word").withRunPerWord(from = 0, pictures = listOf(0..0))
        assertEquals(setOf(4), split.runEnds())
    }

    @Test
    fun `a picture at the end needs no runs`() {
        val text = AnnotatedString("hello there E")
        assertSame(text, text.withRunPerWord(from = 12, pictures = listOf(12..12)))
    }

    @Test
    fun `pictures side by side are skipped as a whole`() {
        val split = AnnotatedString("E F G later on").withRunPerWord(from = 0, pictures = listOf(0..0, 2..2, 4..4))
        assertEquals(setOf(2, 4, 6, 12), split.runEnds())
    }
}
