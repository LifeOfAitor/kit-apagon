package io.github.lifeofaitor.kitapagon.core.mesh

import java.nio.ByteBuffer
import kotlin.random.Random

/**
 * Splits a frame too big for one Bluetooth write on a link into fragment packets that each fit it. The iOS app
 * does it for every link with its own limit (`BLEOutboundFragmentPlanner.swift`), and even an announcement can be
 * too big for the 182 bytes of some iPhones. Each fragment keeps the sender, recipient, timestamp, time to live
 * and route of the original packet and is not signed: the receiver joins them and checks the signature inside
 * (investigación 14, apartado 8).
 */
object FragmentSplitter {
    /** The most data in one fragment, as in the Android app (`MAX_FRAGMENT_SIZE`), which may refuse more. */
    private const val MAX_CHUNK_BYTES = 469

    /** The Bluetooth layer asks for 517-byte writes; a link that leaves less than this is not worth using. */
    private const val MIN_CHUNK_BYTES = 64

    /** Receivers keep at most this many fragments of one packet (`MAX_FRAGMENTS_PER_ID`). */
    private const val MAX_FRAGMENTS = 256

    private const val IDENTIFIER_SIZE = 8
    private const val FRAGMENT_HEADER_SIZE = IDENTIFIER_SIZE + Short.SIZE_BYTES + Short.SIZE_BYTES + Byte.SIZE_BYTES

    /**
     * The fragments of [frame], which encodes [packet], each one at most [maxFrameSize] bytes once encoded; null
     * if the packet is itself a fragment, the link is too small or the packet would need too many fragments.
     */
    fun split(
        packet: MeshPacket,
        frame: ByteArray,
        maxFrameSize: Int,
        random: Random,
    ): List<MeshPacket>? {
        val identifier = random.nextBytes(IDENTIFIER_SIZE)
        val overhead = PacketCodec.encode(fragment(packet, identifier, 0, 1, ByteArray(0))).size
        val chunkSize = minOf(maxFrameSize - overhead, MAX_CHUNK_BYTES)
        val total = if (chunkSize >= MIN_CHUNK_BYTES) (frame.size + chunkSize - 1) / chunkSize else Int.MAX_VALUE
        val canSplit = packet.header.type != MessageTypes.FRAGMENT && total <= MAX_FRAGMENTS
        return if (canSplit) {
            (0 until total).map { index ->
                val slice = frame.copyOfRange(index * chunkSize, minOf(frame.size, (index + 1) * chunkSize))
                fragment(packet, identifier, index, total, slice)
            }
        } else {
            null
        }
    }

    private fun fragment(
        packet: MeshPacket,
        identifier: ByteArray,
        index: Int,
        total: Int,
        slice: ByteArray,
    ): MeshPacket {
        val payload =
            ByteBuffer
                .allocate(FRAGMENT_HEADER_SIZE + slice.size)
                .put(identifier)
                .putShort(index.toShort())
                .putShort(total.toShort())
                .put(packet.header.type.toByte())
                .put(slice)
                .array()
        return MeshPacket(
            header = packet.header.copy(type = MessageTypes.FRAGMENT),
            sender = packet.sender,
            recipient = packet.recipient,
            route = packet.route,
            body = PacketBody.Plain(payload),
            signature = null,
        )
    }
}
