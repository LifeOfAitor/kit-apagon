package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.math.absoluteValue

/** A phone nearby that announced itself with a valid signature. */
class KnownPeer internal constructor(
    val peerId: PeerId,
    val nickname: String,
    internal val signingPublicKey: ByteArray,
    val lastSeenMillis: Long,
)

/**
 * The phones nearby that announced themselves, and the key that verifies each one's packets. An announcement is
 * accepted as BitChat accepts it (`AnnouncementIdentityValidator.kt`): it is recent, the sender identifier comes
 * from its Noise key, and it is signed by the key it carries. The first key seen for an identifier is kept, so a
 * later announcement cannot take over a phone's messages.
 *
 * Without the Noise handshake of private messages nobody proves who they are: anyone can choose any nickname. The
 * app says so before the mesh is turned on (decision 0020).
 */
class PeerDirectory(
    private val clockMillis: () -> Long,
) {
    private val peers = mutableMapOf<PeerId, KnownPeer>()

    /** The phone announced in the packet, if the announcement is valid; it is remembered or refreshed. */
    fun onAnnouncement(packet: MeshPacket): KnownPeer? {
        val now = clockMillis()
        val announcement = validAnnouncement(packet, now) ?: return null
        val known = peers[packet.sender]
        val sameKey = known == null || known.signingPublicKey.contentEquals(announcement.signingPublicKey)
        return if (sameKey) {
            KnownPeer(packet.sender, announcement.nickname, announcement.signingPublicKey, now).also {
                peers[packet.sender] = it
            }
        } else {
            null
        }
    }

    /** Forgets a phone that said goodbye, if the goodbye is really signed by it, and says whether it did. */
    fun onLeave(packet: MeshPacket): Boolean {
        val known = peers[packet.sender]
        val isSignedGoodbye =
            known != null &&
                packet.header.type == MessageTypes.LEAVE &&
                PacketSignatures.isSignedBy(packet, known.signingPublicKey)
        if (isSignedGoodbye) peers.remove(packet.sender)
        return isSignedGoodbye
    }

    fun peer(peerId: PeerId): KnownPeer? = peers[peerId]

    /** The phones heard from within the last [millis], most recent first. */
    fun seenWithin(millis: Long): List<KnownPeer> {
        val now = clockMillis()
        return peers.values.filter { now - it.lastSeenMillis <= millis }.sortedByDescending { it.lastSeenMillis }
    }

    private fun validAnnouncement(
        packet: MeshPacket,
        now: Long,
    ): IdentityAnnouncement? {
        val isRecentAnnouncement =
            packet.header.type == MessageTypes.ANNOUNCE &&
                (packet.header.timestampMillis - now).absoluteValue <= MAX_CLOCK_DIFFERENCE_MILLIS
        return PayloadReader
            .payloadOf(packet)
            ?.takeIf { isRecentAnnouncement }
            ?.let(IdentityAnnouncement::decode)
            ?.takeIf { PeerId.ofNoisePublicKey(it.noisePublicKey) == packet.sender }
            ?.takeIf { PacketSignatures.isSignedBy(packet, it.signingPublicKey) }
    }

    private companion object {
        // The same tolerance as BitChat for phones whose clocks disagree.
        const val MAX_CLOCK_DIFFERENCE_MILLIS = 10 * 60 * 1000L
    }
}

/** Checks the Ed25519 signature of a received packet against the key of the phone that claims to send it. */
object PacketSignatures {
    fun isSignedBy(
        packet: MeshPacket,
        signingPublicKey: ByteArray,
    ): Boolean {
        val signature = packet.signature ?: return false
        return SigningPreimage.candidatesForVerifying(packet).any { Ed25519.verify(signingPublicKey, it, signature) }
    }
}
