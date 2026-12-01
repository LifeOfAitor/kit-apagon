package io.github.lifeofaitor.kitapagon.core.mesh

import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.HAS_RECIPIENT
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.HAS_ROUTE
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.HAS_SIGNATURE
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.IS_COMPRESSED
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.IS_SYNC_RESPONSE
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.SIGNATURE_SIZE
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.VERSION_2
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.hasFlag
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.lengthFieldBytes

/** Turns a frame into a [MeshPacket], throwing [MalformedPacketException] at the first field that is wrong. */
internal object FrameParser {
    fun parse(frame: ByteArray): MeshPacket {
        val reader = FrameReader(frame)
        val version = reader.unsignedByte()
        malformedUnless(FrameLayout.isKnownVersion(version)) { "Unknown version $version." }
        val type = reader.unsignedByte()
        val timeToLive = reader.unsignedByte()
        val timestamp = reader.long()
        val flags = reader.unsignedByte()
        val payloadLength = readLength(reader, version)
        val sender = readPeerId(reader)
        val recipient = if (hasFlag(flags, HAS_RECIPIENT)) readPeerId(reader) else null
        val route = if (version == VERSION_2 && hasFlag(flags, HAS_ROUTE)) readRoute(reader) else emptyList()
        val body = readBody(reader, type, version, payloadLength, hasFlag(flags, IS_COMPRESSED))
        return MeshPacket(
            header = PacketHeader(version, type, timeToLive, timestamp, hasFlag(flags, IS_SYNC_RESPONSE)),
            sender = sender,
            recipient = recipient,
            route = route,
            body = body,
            signature = if (hasFlag(flags, HAS_SIGNATURE)) reader.bytes(SIGNATURE_SIZE) else null,
        )
    }

    private fun readLength(
        reader: FrameReader,
        version: Int,
    ): Long = if (version == VERSION_2) reader.unsignedInt() else reader.unsignedShort().toLong()

    private fun readPeerId(reader: FrameReader): PeerId = PeerId.of(reader.bytes(PeerId.SIZE_IN_BYTES))

    private fun readRoute(reader: FrameReader): List<PeerId> = List(reader.unsignedByte()) { readPeerId(reader) }

    private fun readBody(
        reader: FrameReader,
        type: Int,
        version: Int,
        payloadLength: Long,
        isCompressed: Boolean,
    ): PacketBody {
        val limit = PayloadLimits.maxPayloadBytes(type).toLong()
        if (!isCompressed) {
            malformedUnless(payloadLength <= limit) { "A payload of $payloadLength bytes is over the limit." }
            return PacketBody.Plain(reader.bytes(payloadLength.toInt()))
        }
        val sizeFieldBytes = lengthFieldBytes(version)
        malformedUnless(payloadLength in (sizeFieldBytes + 1L)..limit) { "Wrong compressed length." }
        val expandedSize = readLength(reader, version)
        val compressedSize = payloadLength - sizeFieldBytes
        // Both checks come before any allocation, so a tiny frame cannot claim to expand to gigabytes.
        malformedUnless(expandedSize in 1..limit) { "Expands to $expandedSize bytes." }
        malformedUnless(expandedSize <= compressedSize * PayloadLimits.maxDeflateRatio(type)) {
            "Expands more than DEFLATE can."
        }
        return PacketBody.Compressed(reader.bytes(compressedSize.toInt()), expandedSize.toInt())
    }
}
