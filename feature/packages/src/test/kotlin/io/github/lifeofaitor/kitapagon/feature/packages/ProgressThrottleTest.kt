package io.github.lifeofaitor.kitapagon.feature.packages

import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressThrottleTest {
    private var nowMillis = 0L
    private val everyPercent = ProgressThrottle(minimumStepPercent = 1) { nowMillis }

    @Test
    fun reportsEachPercentageOnlyOnce() {
        assertEquals(0, report(bytes = 0))
        assertNull(report(bytes = 9, afterMillis = 1_000))
        assertEquals(1, report(bytes = 10))
        assertEquals(100, report(bytes = 1_000, afterMillis = 1_000))
        assertNull(report(bytes = 1_000, afterMillis = 1_000))
        assertEquals(0, DownloadProgress(0, 0).percent())
    }

    @Test
    fun aFastDownloadReportsOnceASecondAndAlwaysItsEnd() {
        assertEquals(0, report(bytes = 0))
        assertNull(report(bytes = 300, afterMillis = 400))
        assertNull(report(bytes = 600, afterMillis = 400))
        assertEquals(90, report(bytes = 900, afterMillis = 400))
        assertEquals(100, report(bytes = 1_000, afterMillis = 100))
    }

    @Test
    fun theNotificationWaitsForItsStep() {
        val everyFivePercent = ProgressThrottle(minimumStepPercent = 5) { nowMillis }

        assertEquals(0, everyFivePercent.newPercentOrNull(DownloadProgress(0, 1_000)))
        nowMillis += 10_000
        assertNull(everyFivePercent.newPercentOrNull(DownloadProgress(40, 1_000)))
        assertEquals(7, everyFivePercent.newPercentOrNull(DownloadProgress(70, 1_000)))
    }

    private fun report(
        bytes: Long,
        afterMillis: Long = 0,
    ): Int? {
        nowMillis += afterMillis
        return everyPercent.newPercentOrNull(DownloadProgress(bytes, TOTAL_BYTES))
    }

    private companion object {
        const val TOTAL_BYTES = 1_000L
    }
}
