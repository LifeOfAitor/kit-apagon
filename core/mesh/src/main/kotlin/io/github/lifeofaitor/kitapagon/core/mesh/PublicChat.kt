package io.github.lifeofaitor.kitapagon.core.mesh

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/** A message of the public chat of the mesh, from a phone that announced itself. */
class PublicMessage(
    val sender: PeerId,
    val nickname: String,
    val text: String,
    val timestampMillis: Long,
)

/**
 * Reads and writes the public chat of BitChat: signed messages to everyone with the text in UTF-8
 * (`BLEPublicMessageHandler.swift`). A message is shown only if its sender announced itself and signed it, it is
 * not older than 6 hours, as in iOS, and not from more than 10 minutes in the future.
 */
class PublicChat(
    private val identity: MeshIdentity,
    private val peers: PeerDirectory,
    private val clockMillis: () -> Long,
) {
    /** The message in the packet, or null if it is not a valid public message from a known phone. */
    fun read(packet: MeshPacket): PublicMessage? {
        val peer = peers.peer(packet.sender) ?: return null
        val valid =
            isPublicMessage(packet) &&
                isFresh(packet.header.timestampMillis) &&
                PacketSignatures.isSignedBy(packet, peer.signingPublicKey)
        val text = if (valid) PayloadReader.payloadOf(packet)?.let(::strictUtf8) else null
        return text?.let { PublicMessage(packet.sender, peer.nickname, it, packet.header.timestampMillis) }
    }

    /** A signed message from this phone to everyone, or null if the text is empty or too long. */
    fun compose(text: String): MeshPacket? {
        val bytes = text.trim().toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty() || bytes.size > MAX_MESSAGE_BYTES) return null
        return identity.sign(packetFromThisPhone(MessageTypes.MESSAGE, PeerId.BROADCAST, bytes))
    }

    /** This phone's signed announcement, which other phones need before they show its messages. */
    fun announcement(): MeshPacket =
        identity.sign(packetFromThisPhone(MessageTypes.ANNOUNCE, recipient = null, identity.announcement().encode()))

    /** This phone's signed goodbye, sent when the mesh is turned off. */
    fun leave(): MeshPacket = identity.sign(packetFromThisPhone(MessageTypes.LEAVE, recipient = null, ByteArray(0)))

    private fun packetFromThisPhone(
        type: Int,
        recipient: PeerId?,
        payload: ByteArray,
    ) = MeshPacket(
        header = PacketHeader(1, type, RelayRule.ORIGINAL_TIME_TO_LIVE, clockMillis()),
        sender = identity.peerId,
        recipient = recipient,
        route = emptyList(),
        body = PacketBody.Plain(payload),
        signature = null,
    )

    // BitChat for iPhone sends its public messages without a recipient; this phone writes the broadcast one, which
    // iPhone also accepts. Both are messages to everyone (seen between real phones on 2026-12-06).
    private fun isPublicMessage(packet: MeshPacket): Boolean =
        packet.header.type == MessageTypes.MESSAGE &&
            (packet.recipient == null || packet.recipient == PeerId.BROADCAST)

    private fun isFresh(timestampMillis: Long): Boolean =
        clockMillis() - timestampMillis in -MAX_FUTURE_MILLIS..MAX_AGE_MILLIS

    companion object {
        /**
         * BitChat does not compress payloads under 100 bytes, so every app signs the same bytes. Longer messages wait
         * until they can be tested against iOS and Android on real phones (investigación 14).
         */
        const val MAX_MESSAGE_BYTES = 99

        private const val MAX_AGE_MILLIS = 6 * 60 * 60 * 1000L
        private const val MAX_FUTURE_MILLIS = 10 * 60 * 1000L
    }
}

// Swift rejects invalid UTF-8 instead of replacing it, so a text must be valid to be accepted.
internal fun strictUtf8(bytes: ByteArray): String? =
    try {
        Charsets.UTF_8
            .newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (expectedForInvalidText: CharacterCodingException) {
        null
    }
