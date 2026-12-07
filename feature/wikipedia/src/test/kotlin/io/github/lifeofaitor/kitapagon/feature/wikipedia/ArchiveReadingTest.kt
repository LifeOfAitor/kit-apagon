package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.zim.ZimFormatException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class ArchiveReadingTest {
    @Test
    fun givesWhatWasRead() {
        assertEquals("Hipotermia", readOr("nada") { "Hipotermia" })
    }

    @Test
    fun aDamagedOrUnreadableFileGivesTheFallback() {
        assertEquals("nada", readOr("nada") { throw ZimFormatException("damaged") })
        assertEquals("nada", readOr("nada") { throw IOException("closed") })
    }

    @Test
    fun aMistakeOfTheAppIsNotHidden() {
        assertThrows(IllegalStateException::class.java) { readOr("nada") { error("bug") } }
    }
}
