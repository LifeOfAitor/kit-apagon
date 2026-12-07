package io.github.lifeofaitor.kitapagon.core.mesh

/**
 * A packet of the BitChat mesh (WHITEPAPER.md, section 4.1). The body keeps the payload exactly as it came on
 * the wire, compressed or not: the sender's signature covers those bytes, and two DEFLATE encoders may compress
 * the same text differently, so compressing again could break a valid signature.
 */
class MeshPacket(
    val header: PacketHeader,
    val sender: PeerId,
    /**
     * [PeerId.BROADCAST] for everyone, or null when the packet has no recipient: an announcement, or a public
     * message from BitChat for iPhone.
     */
    val recipient: PeerId?,
    /** The phones a version 2 packet must pass through, chosen by the sender; empty if it floods the mesh. */
    val route: List<PeerId>,
    val body: PacketBody,
    /** Ed25519 signature of the sender, 64 bytes, or null if the packet is not signed. */
    val signature: ByteArray?,
) {
    internal fun withSignature(signature: ByteArray): MeshPacket =
        MeshPacket(header, sender, recipient, route, body, signature.copyOf())

    /** The same packet with another time to live, as a relay sends it on. */
    internal fun withTimeToLive(timeToLive: Int): MeshPacket =
        MeshPacket(header.copy(timeToLive = timeToLive), sender, recipient, route, body, signature)

    /** The packet as its sender signed it: without signature, with the time to live at 0 and unmarked. */
    internal fun unsigned(): MeshPacket =
        MeshPacket(
            header = header.copy(timeToLive = 0, isSyncResponse = false),
            sender = sender,
            recipient = recipient,
            route = route,
            body = body,
            signature = null,
        )
}

/** The fixed fields at the start of every frame. */
data class PacketHeader(
    /** 1, or 2 for packets that may carry a route and longer payloads. */
    val version: Int,
    val type: Int,
    /** How many more times the packet may be relayed. Signatures leave it out, so relays can lower it. */
    val timeToLive: Int,
    /** When the sender created the packet, in milliseconds since 1970. */
    val timestampMillis: Long,
    /** iOS marks the packets it sends in answer to a history request; the mark is not signed. */
    val isSyncResponse: Boolean = false,
)

/** The payload of a packet as it is written on the wire. */
sealed interface PacketBody {
    val wireBytes: ByteArray

    class Plain(
        override val wireBytes: ByteArray,
    ) : PacketBody

    /** Raw DEFLATE data and the size it must expand to. */
    class Compressed(
        override val wireBytes: ByteArray,
        val expandedSize: Int,
    ) : PacketBody
}
