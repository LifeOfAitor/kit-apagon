package io.github.lifeofaitor.kitapagon.feature.packages

import android.os.SystemClock
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadProgress

/**
 * Lets a download report its progress once it has moved [minimumStepPercent] since the last report and a second has
 * passed. Each report of the screen is a write to the database of WorkManager, and each one of the notification is an
 * update Android draws; a fast connection wrote a hundred of each in a few seconds (Moto G7 Plus, 2026-12-08). The
 * start and the end are always reported.
 */
internal class ProgressThrottle(
    private val minimumStepPercent: Int,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) {
    private var reportedPercent: Int? = null
    private var reportedAtMillis = 0L

    fun newPercentOrNull(progress: DownloadProgress): Int? {
        val percent = progress.percent()
        if (!isDue(percent, progress.isComplete())) return null
        reportedPercent = percent
        reportedAtMillis = now()
        return percent
    }

    private fun isDue(
        percent: Int,
        isComplete: Boolean,
    ): Boolean {
        val last = reportedPercent ?: return true
        val hasMoved = percent - last >= minimumStepPercent
        val hasWaited = now() - reportedAtMillis >= MINIMUM_INTERVAL_MILLIS
        return percent != last && (isComplete || (hasMoved && hasWaited))
    }

    private fun DownloadProgress.isComplete() = downloadedBytes >= totalBytes

    private companion object {
        const val MINIMUM_INTERVAL_MILLIS = 1_000L
    }
}
