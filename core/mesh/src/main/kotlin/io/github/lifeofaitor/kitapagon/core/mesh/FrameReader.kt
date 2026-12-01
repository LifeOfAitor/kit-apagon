package io.github.lifeofaitor.kitapagon.core.mesh

import java.nio.ByteBuffer

/** Data from another phone that does not follow the protocol; it is dropped, never trusted. */
internal class MalformedPacketException(
    message: String,
) : Exception(message)

internal fun malformedUnless(
    condition: Boolean,
    reason: () -> String,
) {
    if (!condition) throw MalformedPacketException(reason())
}

/** Reads big-endian fields from a frame, failing instead of reading past its end. */
internal class FrameReader(
    frame: ByteArray,
) {
    private val buffer = ByteBuffer.wrap(frame)

    fun unsignedByte(): Int {
        requireRemaining(Byte.SIZE_BYTES)
        return buffer.get().toUByte().toInt()
    }

    fun unsignedShort(): Int {
        requireRemaining(Short.SIZE_BYTES)
        return buffer.getShort().toUShort().toInt()
    }

    fun unsignedInt(): Long {
        requireRemaining(Int.SIZE_BYTES)
        return buffer.getInt().toUInt().toLong()
    }

    fun long(): Long {
        requireRemaining(Long.SIZE_BYTES)
        return buffer.getLong()
    }

    fun bytes(count: Int): ByteArray {
        requireRemaining(count)
        return ByteArray(count).also { buffer.get(it) }
    }

    private fun requireRemaining(count: Int) {
        malformedUnless(count >= 0 && buffer.remaining() >= count) { "The frame ends before its fields do." }
    }
}
