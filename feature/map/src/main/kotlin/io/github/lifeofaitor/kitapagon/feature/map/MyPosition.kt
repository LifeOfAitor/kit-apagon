package io.github.lifeofaitor.kitapagon.feature.map

import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicPoint

/** Where the phone is, give or take [accuracyMeters], measured [elapsedRealtimeMillis] after the phone started. */
internal data class MyPosition(
    val point: GeographicPoint,
    val accuracyMeters: Float,
    val elapsedRealtimeMillis: Long,
) {
    /**
     * Whether this reading should take the place of [shown]. A newer one does if it is at least as precise, or once
     * [shown] is outdated, as when the satellites are lost indoors and only the network still answers.
     */
    fun replaces(shown: MyPosition?): Boolean {
        if (shown == null) return true
        val millisLater = elapsedRealtimeMillis - shown.elapsedRealtimeMillis
        return millisLater >= 0 && (accuracyMeters <= shown.accuracyMeters || millisLater > OUTDATED_AFTER_MILLIS)
    }
}

// While it sees the satellites the GPS answers every second; several seconds of silence mean it lost them.
private const val OUTDATED_AFTER_MILLIS = 10_000L
