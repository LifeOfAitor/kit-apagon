package io.github.lifeofaitor.kitapagon.core.mesh

import io.github.lifeofaitor.kitapagon.core.mesh.RelayedMessageTypes.COURIER_ENVELOPE
import io.github.lifeofaitor.kitapagon.core.mesh.RelayedMessageTypes.NOISE_ENCRYPTED
import io.github.lifeofaitor.kitapagon.core.mesh.RelayedMessageTypes.NOISE_HANDSHAKE
import io.github.lifeofaitor.kitapagon.core.mesh.RelayedMessageTypes.NOSTR_CARRIER
import io.github.lifeofaitor.kitapagon.core.mesh.RelayedMessageTypes.PING
import io.github.lifeofaitor.kitapagon.core.mesh.RelayedMessageTypes.PONG
import io.github.lifeofaitor.kitapagon.core.mesh.RelayedMessageTypes.REQUEST_SYNC
import io.github.lifeofaitor.kitapagon.core.mesh.RelayedMessageTypes.VOICE_FRAME

/** Relay a packet with this time to live, after a random wait in this range so duplicates can cancel it. */
data class RelayDecision(
    val timeToLive: Int,
    val delayMillis: IntRange,
)

/**
 * Whether and how to relay a received packet: the hop limits and waits of BitChat (`RelayController.swift`,
 * WHITEPAPER.md section 4.2). The more direct links a phone has, the fewer hops it gives a packet, and the longer
 * the random wait, so neighbours that received the same packet do not all transmit at the same instant.
 */
object RelayRule {
    const val ORIGINAL_TIME_TO_LIVE = 7
    const val DENSE_DEGREE = 6
    private const val DENSE_TIME_TO_LIVE = 5
    private const val MESSAGE_TIME_TO_LIVE = 6
    private const val THIN_CHAIN_DEGREE = 2
    private const val MINIMUM_RELAYED_TIME_TO_LIVE = 2

    private val handshakeDelay = 10..35
    private val directedDelay = 20..60
    private val fragmentDelay = 8..25

    private const val CROWDED_DEGREE = 10
    private val sparseDelay = 10..40
    private val mediumDelay = 60..150
    private val denseDelay = 80..180
    private val crowdedDelay = 100..220

    private val directedTypes = setOf(NOISE_ENCRYPTED, COURIER_ENVELOPE, PING, PONG, NOSTR_CARRIER)

    /** How to relay the packet, or null if it must not be relayed. [degree] is the number of direct links. */
    fun decide(
        packet: MeshPacket,
        localPeerId: PeerId,
        degree: Int,
    ): RelayDecision? {
        val timeToLive = minOf(packet.header.timeToLive, ORIGINAL_TIME_TO_LIVE)
        val type = packet.header.type
        val directed = packet.recipient != null && packet.recipient != PeerId.BROADCAST
        return when {
            // A history request asks every neighbour for its whole archive, so it never leaves the first hop.
            type == REQUEST_SYNC -> {
                null
            }

            timeToLive <= 1 || packet.sender == localPeerId || packet.recipient == localPeerId -> {
                null
            }

            type == NOISE_HANDSHAKE -> {
                RelayDecision(timeToLive - 1, handshakeDelay)
            }

            directed && (type in directedTypes || type == MessageTypes.FRAGMENT) -> {
                RelayDecision(timeToLive - 1, directedDelay)
            }

            type == MessageTypes.FRAGMENT || type == VOICE_FRAME -> {
                fragmentDecision(timeToLive, degree)
            }

            else -> {
                RelayDecision(broadcastLimit(timeToLive, type, degree) - 1, broadcastDelay(degree))
            }
        }
    }

    private fun fragmentDecision(
        timeToLive: Int,
        degree: Int,
    ): RelayDecision? {
        val limit = minOf(timeToLive, if (degree >= DENSE_DEGREE) DENSE_TIME_TO_LIVE else ORIGINAL_TIME_TO_LIVE)
        return if (limit > 1) RelayDecision(limit - 1, fragmentDelay) else null
    }

    // iOS also gives urgent board posts the announcement headroom; it reads a flag inside them that this app does
    // not parse, so board posts relay as ordinary broadcasts, one hop shorter in medium-density meshes.
    private fun broadcastLimit(
        timeToLive: Int,
        type: Int,
        degree: Int,
    ): Int =
        when {
            degree >= DENSE_DEGREE -> minOf(timeToLive, DENSE_TIME_TO_LIVE)
            degree <= THIN_CHAIN_DEGREE -> timeToLive
            type == MessageTypes.ANNOUNCE -> timeToLive
            else -> minOf(timeToLive, MESSAGE_TIME_TO_LIVE)
        }.coerceAtLeast(MINIMUM_RELAYED_TIME_TO_LIVE)

    private fun broadcastDelay(degree: Int): IntRange =
        when {
            degree <= THIN_CHAIN_DEGREE -> sparseDelay
            degree < DENSE_DEGREE -> mediumDelay
            degree < CROWDED_DEGREE -> denseDelay
            else -> crowdedDelay
        }
}
