package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.os.Handler
import io.github.lifeofaitor.kitapagon.core.mesh.RadioConditions
import io.github.lifeofaitor.kitapagon.core.mesh.RadioProfile
import io.github.lifeofaitor.kitapagon.feature.mesh.MeshPermissions

/**
 * Keeps the search, the advertising and the announcements at the rhythm of the radio profile, and changes it when
 * the battery, the charger, the open app or the links change. Every call comes from the radio thread.
 */
internal class RadioRhythm(
    private val handler: Handler,
    private val scanner: MeshScanner?,
    private val advertiser: MeshAdvertiser?,
    private val sdkInt: Int,
    announce: () -> Unit,
) {
    var profile: RadioProfile? = null
        private set
    private var isSearching = false
    private var isServiceReady = false

    private val repeatAnnouncement =
        object : Runnable {
            override fun run() {
                announce()
                profile?.let { handler.postDelayed(this, it.announceIntervalMillis) }
            }
        }

    fun apply(conditions: RadioConditions) {
        val next = RadioProfile.of(conditions)
        val previous = profile
        profile = next
        if (isServiceReady && previous?.mode != next.mode) advertiser?.start(next.mode)
        updateSearch(previous, next, conditions.isAppOpen)
        if (previous?.announceIntervalMillis != next.announceIntervalMillis) {
            handler.removeCallbacks(repeatAnnouncement)
            handler.postDelayed(repeatAnnouncement, next.announceIntervalMillis)
        }
    }

    /** The server has its service: other phones can now connect, so the phone starts advertising. */
    fun onServiceReady() {
        isServiceReady = true
        profile?.let { advertiser?.start(it.mode) }
    }

    /** Starts the search again at once, if the phone is searching now. */
    fun restartSearch() {
        if (isSearching) scanner?.restart()
    }

    fun stop() {
        profile = null
        handler.removeCallbacks(repeatAnnouncement)
        scanner?.stop()
        advertiser?.close()
    }

    // On Android 10 and 11 a search in the background needs the location all the time, which the app does not
    // ask for (decision 0020): there it only searches with the app open, and keeps advertising.
    private fun updateSearch(
        previous: RadioProfile?,
        next: RadioProfile,
        isAppOpen: Boolean,
    ) {
        val maySearch = isAppOpen || !MeshPermissions.searchesOnlyWithTheAppOpen(sdkInt)
        if (!maySearch) {
            scanner?.stop()
        } else if (!isSearching || previous != next) {
            scanner?.start(next)
        }
        isSearching = maySearch
    }
}
