package io.github.lifeofaitor.kitapagon.core.mesh

/**
 * Reads and writes the binary frames of the BitChat mesh exactly as the iOS app does
 * (`BinaryProtocol.swift`, WHITEPAPER.md section 4.1): version, type, time to live, timestamp, flags and payload
 * length; then sender, optional recipient, optional route (version 2), payload and optional signature, all
 * big-endian.
 */
object PacketCodec {
    /**
     * The packet in a frame received from another phone, or null if the frame breaks the protocol or its limits.
     * Bytes after the packet, such as padding, are allowed, as in the iOS app.
     */
    fun decode(frame: ByteArray): MeshPacket? =
        try {
            FrameParser.parse(frame)
        } catch (expectedForFramesThatBreakTheProtocol: MalformedPacketException) {
            null
        }

    /** The frame of a packet, without padding unless [padding] says how to add it. */
    fun encode(
        packet: MeshPacket,
        padding: PaddingRule? = null,
    ): ByteArray {
        val frame = FrameComposer.compose(packet)
        return padding?.pad(frame) ?: frame
    }

    /**
     * A copy of a received frame with another time to live, for a relay. Everything else stays byte for byte,
     * padding and compression included, so the signature still matches.
     */
    fun withTimeToLive(
        frame: ByteArray,
        timeToLive: Int,
    ): ByteArray {
        require(timeToLive in 0..UByte.MAX_VALUE.toInt()) { "The time to live is a single byte." }
        return frame.copyOf().also { it[FrameLayout.TIME_TO_LIVE_OFFSET] = timeToLive.toByte() }
    }
}

/** Where each field of a frame lives and what each flag means. */
internal object FrameLayout {
    const val VERSION_1 = 1
    const val VERSION_2 = 2
    const val SIGNATURE_SIZE = 64
    const val MAX_ROUTE_LENGTH = 255

    /** After the version and the type. */
    const val TIME_TO_LIVE_OFFSET = 2

    const val HAS_RECIPIENT = 0x01
    const val HAS_SIGNATURE = 0x02
    const val IS_COMPRESSED = 0x04
    const val HAS_ROUTE = 0x08
    const val IS_SYNC_RESPONSE = 0x10

    fun isKnownVersion(version: Int): Boolean = version == VERSION_1 || version == VERSION_2

    /** Version 2 uses four bytes for lengths, version 1 two. */
    fun lengthFieldBytes(version: Int): Int = if (version == VERSION_2) Int.SIZE_BYTES else Short.SIZE_BYTES

    fun hasFlag(
        flags: Int,
        flag: Int,
    ): Boolean = flags and flag != 0
}
