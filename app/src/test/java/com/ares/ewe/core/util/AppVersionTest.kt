package com.ares.ewe.core.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {
    @Test
    fun `compares by number and not by text`() {
        assertTrue(isVersionNewer("1.10.0", than = "1.9.9"))
        assertFalse(isVersionNewer("1.1.8", than = "1.1.9"))
    }

    @Test
    fun `missing parts count as zero`() {
        assertFalse(isVersionNewer("1.2", than = "1.2.0"))
        assertTrue(isVersionNewer("1.2.1", than = "1.2"))
    }

    @Test
    fun `ignores the dev suffix`() {
        assertFalse(isVersionNewer("1.1.9", than = "1.1.9-dev"))
        assertTrue(isVersionNewer("1.2.0", than = "1.1.9-dev"))
    }
}
