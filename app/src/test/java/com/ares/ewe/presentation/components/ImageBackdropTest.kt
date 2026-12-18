package com.ares.ewe.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageBackdropTest {
    private val white = 0xFFFFFFFF.toInt()
    private val brown = 0xFF6B4A32.toInt()

    @Test
    fun `product on white background needs no backdrop`() {
        // Dark column in the middle reaches top and bottom, like a tall bottle.
        val pixels = IntArray(8 * 12) { if (it % 8 in 3..4) brown else white }
        assertTrue(hasLightEdges(pixels, 8, 12, barsOnSides = true))
    }

    @Test
    fun `photo with its own background needs a backdrop`() {
        val pixels = IntArray(8 * 12) { if (it < 8 * 3) white else brown }
        assertFalse(hasLightEdges(pixels, 8, 12, barsOnSides = true))
    }

    @Test
    fun `blur keeps flat colors and opacity`() {
        val result = blurPixels(IntArray(8 * 12) { brown }, 8, 12)
        assertTrue(result.all { it == brown })
        assertEquals(96, result.size)
    }
}
