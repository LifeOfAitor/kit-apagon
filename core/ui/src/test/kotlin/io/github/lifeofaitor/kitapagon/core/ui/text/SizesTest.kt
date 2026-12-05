package io.github.lifeofaitor.kitapagon.core.ui.text

import org.junit.Assert.assertEquals
import org.junit.Test

class SizesTest {
    @Test
    fun writesSmallFilesWithOneDecimalAsMapsAre() {
        assertEquals("3,6 MB", spanishSizeOf(3_600_000))
        assertEquals("0,0 MB", spanishSizeOf(0))
        assertEquals("99,9 MB", spanishSizeOf(99_900_000))
    }

    @Test
    fun writesLargerFilesInWholeMegabytesAndThenInGigabytes() {
        assertEquals("171 MB", spanishSizeOf(171_000_000))
        assertEquals("999 MB", spanishSizeOf(999_000_000))
        assertEquals("13,3 GB", spanishSizeOf(13_298_000_000))
        assertEquals("36,5 GB", spanishSizeOf(36_517_000_000))
    }
}
