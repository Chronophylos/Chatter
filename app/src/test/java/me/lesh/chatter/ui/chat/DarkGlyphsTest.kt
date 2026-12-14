package me.lesh.chatter.ui.chat

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DarkGlyphsTest {
    private val clear = 0x00000000
    private val black = 0xFF000000.toInt()
    private val darkGray = 0xFF24292F.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private val red = 0xFFFF0000.toInt()

    /** Half shape, half see-through. */
    private fun icon(shape: Int, background: Int = clear) = IntArray(100) { if (it < 50) shape else background }

    @Test
    fun aDarkShapeOnNothingIsAGlyph() {
        assertTrue(DarkGlyphs.isDarkGlyph(icon(black)))
        assertTrue(DarkGlyphs.isDarkGlyph(icon(darkGray)))
    }

    @Test
    fun aFewLighterEdgePixelsStillCount() {
        val pixels = icon(black).also { it[0] = 0xFF808080.toInt() }
        assertTrue(DarkGlyphs.isDarkGlyph(pixels))
    }

    @Test
    fun iconsWithColorOrABackgroundStay() {
        assertFalse(DarkGlyphs.isDarkGlyph(icon(red)))
        assertFalse(DarkGlyphs.isDarkGlyph(icon(white)))
        // A white logo on a black tile: the tile is its background.
        assertFalse(DarkGlyphs.isDarkGlyph(icon(white, black)))
        // A plain dark square leaves nothing to tell shape from background.
        assertFalse(DarkGlyphs.isDarkGlyph(IntArray(100) { black }))
        assertFalse(DarkGlyphs.isDarkGlyph(IntArray(100) { clear }))
        assertFalse(DarkGlyphs.isDarkGlyph(IntArray(0)))
    }

    @Test
    fun recoloringKeepsEachPixelsAlpha() {
        val halfBlack = 0x80000000.toInt()
        assertArrayEquals(
            intArrayOf(0xFFE0E0E0.toInt(), 0x80E0E0E0.toInt(), 0x00E0E0E0),
            DarkGlyphs.recolor(intArrayOf(black, halfBlack, clear), 0xFFE0E0E0.toInt()),
        )
    }
}
