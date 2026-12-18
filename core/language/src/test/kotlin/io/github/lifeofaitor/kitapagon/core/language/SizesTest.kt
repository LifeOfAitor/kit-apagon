package io.github.lifeofaitor.kitapagon.core.language

import kotlin.test.Test
import kotlin.test.assertEquals

class SizesTest {
    @Test
    fun writesSmallFilesWithOneDecimalAsMapsAre() {
        assertEquals("3,6 MB", readableSizeOf(3_600_000))
        assertEquals("0,0 MB", readableSizeOf(0))
        assertEquals("99,9 MB", readableSizeOf(99_900_000))
    }

    @Test
    fun writesLargerFilesInWholeMegabytesAndThenInGigabytes() {
        assertEquals("171 MB", readableSizeOf(171_000_000))
        assertEquals("999 MB", readableSizeOf(999_000_000))
        assertEquals("13,3 GB", readableSizeOf(13_298_000_000))
        assertEquals("36,5 GB", readableSizeOf(36_517_000_000))
    }
}
