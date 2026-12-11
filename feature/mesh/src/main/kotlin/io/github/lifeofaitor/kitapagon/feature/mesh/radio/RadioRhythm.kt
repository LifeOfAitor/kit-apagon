package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.os.Handler
import io.github.lifeofaitor.kitapagon.core.mesh.RadioConditions
import io.github.lifeofaitor.kitapagon.core.mesh.RadioProfile
import io.github.lifeofaitor.kitapagon.feature.mesh.MeshPermissions

/**
 * Keeps the search, the advertising and the announcements at the rhythm of the radio profile, and changes it when
 * the battery, the charger, the open app, the links or, up to Android 11, the location change. Every call comes
 * from the radio thread.
 */
internal class RadioRhythm(
    private val handler: Handler,
    private val scanner: MeshScanner?,
    private val advertiser: MeshAdvertiser?,
    private val sdkInt: Int,
    private var isLocationOn: Boolean,
    announce: () -> Unit,
) {
    var profile: RadioProfile? = null
        private set
    private var isSearching = false
    private var isServiceReady = false
    private var isAppOpen = false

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
        isAppOpen = conditions.isAppOpen
        if (isServiceReady && previous?.mode != next.mode) advertiser?.start(next.mode)
        updateSearch(restart = previous != next)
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

    /**
     * Up to Android 11 Android keeps a search running with the location off, but throws away everything it finds, so
     * the phone stops searching meanwhile. A search started with the location off may go on finding nothing after it
     * comes on, so the phone always starts a fresh one then.
     */
    fun setLocationOn(isOn: Boolean) {
        if (isOn == isLocationOn) return
        isLocationOn = isOn
        updateSearch(restart = false)
    }

    fun stop() {
        profile = null
        handler.removeCallbacks(repeatAnnouncement)
        scanner?.stop()
        advertiser?.close()
    }

    // On Android 10 and 11 a search in the background needs the location all the time, which the app does not
    // ask for (decision 0020): there it only searches with the app open, and keeps advertising. Without the location
    // switched on, up to Android 11, it keeps advertising too.
    private fun updateSearch(restart: Boolean) {
        val current = profile ?: return
        val maySearch =
            (isAppOpen || !MeshPermissions.searchesOnlyWithTheAppOpen(sdkInt)) &&
                (isLocationOn || !MeshPermissions.asksForLocation(sdkInt))
        if (!maySearch) {
            scanner?.stop()
        } else if (!isSearching || restart) {
            scanner?.start(current)
        }
        isSearching = maySearch
    }
}
