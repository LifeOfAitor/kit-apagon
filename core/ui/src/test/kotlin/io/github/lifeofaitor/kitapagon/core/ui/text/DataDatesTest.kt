package io.github.lifeofaitor.kitapagon.core.ui.text

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

// Runs on Android 8 and on the target version, whose month names come from the system.
@RunWith(AndroidJUnit4::class)
class DataDatesTest {
    @Test
    fun writesTheDateAsItIsReadInSpain() {
        assertEquals("2 de diciembre de 2026", spanishLongDateOf("2026-12-02"))
        assertEquals("28 de febrero de 2027", spanishLongDateOf("2027-02-28"))
    }

    @Test
    fun leavesOutWhatIsNotADate() {
        assertNull(spanishLongDateOf("2026-13-45"))
        assertNull(spanishLongDateOf("diciembre"))
    }

    @Test
    fun writesTheMonthAsItIsReadInSpain() {
        assertEquals("octubre de 2026", spanishMonthOf("2026-10"))
        assertEquals("enero de 2027", spanishMonthOf("2027-01"))
        assertNull(spanishMonthOf("2026-13"))
        assertNull(spanishMonthOf("2026-10-02"))
    }
}
