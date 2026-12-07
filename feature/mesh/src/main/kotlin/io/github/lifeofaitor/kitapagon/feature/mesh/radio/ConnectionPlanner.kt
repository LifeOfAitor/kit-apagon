package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.mesh.RadioProfile

/** A phone that the search found advertising the BitChat service. */
internal data class FoundPhone(
    val address: String,
    /** The identifier it advertises, if it does: BitChat for Android does, iOS does not. */
    val peerId: PeerId?,
    val signalDbm: Int,
)

/** The links of this phone, finished or still being set up, as the planner needs them. */
internal data class LinkSnapshot(
    val addresses: Set<String>,
    val peerIds: Set<PeerId>,
) {
    val count: Int get() = addresses.size
}

/**
 * Decides which phones found by the search to connect to, as BitChat for Android does (investigación 14,
 * apartado 8): never one already linked in either direction, never one with too weak a signal for the radio
 * mode, no more than the links of the profile, and at most 3 attempts 5 seconds apart, then a 10-second rest.
 */
internal class ConnectionPlanner(
    private val clockMillis: () -> Long,
) {
    private class Attempts(
        val count: Int,
        val lastMillis: Long,
    )

    private val attempts = mutableMapOf<String, Attempts>()

    /** True when [phone] should be connected now; the answer counts as an attempt. */
    fun shouldConnect(
        phone: FoundPhone,
        links: LinkSnapshot,
        profile: RadioProfile,
    ): Boolean {
        val isNew = phone.address !in links.addresses && (phone.peerId == null || phone.peerId !in links.peerIds)
        val fits = phone.signalDbm >= profile.mode.minimumSignalDbm && links.count < profile.maxConnections
        val connect = isNew && fits && mayTry(phone.address)
        if (connect) countAttempt(phone.address)
        return connect
    }

    /** The phone is linked: its failed attempts no longer count. */
    fun onLinked(address: String) {
        attempts.remove(address)
    }

    private fun mayTry(address: String): Boolean {
        val previous = attempts[address] ?: return true
        val sinceLast = clockMillis() - previous.lastMillis
        return sinceLast > REST_MILLIS || (previous.count < MAX_ATTEMPTS && sinceLast > RETRY_MILLIS)
    }

    private fun countAttempt(address: String) {
        val previous = attempts[address]
        val now = clockMillis()
        val count = if (previous == null || now - previous.lastMillis > REST_MILLIS) 1 else previous.count + 1
        attempts[address] = Attempts(count, now)
        attempts.entries.removeAll { now - it.value.lastMillis > FORGET_MILLIS }
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
        const val RETRY_MILLIS = 5_000L
        const val REST_MILLIS = 2 * RETRY_MILLIS

        // A phone whose address changed is never seen again under the old one, so old attempts are dropped.
        const val FORGET_MILLIS = 60_000L
    }
}
