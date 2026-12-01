package io.github.lifeofaitor.kitapagon.core.mesh

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.zip.Deflater

/** Frames written byte by byte as WHITEPAPER.md section 4.1 describes them, independently of [PacketCodec]. */
object Frames {
    val SENDER = byteArrayOf(0x01, 0x23, 0x45, 0x67, 0x89.toByte(), 0xAB.toByte(), 0xCD.toByte(), 0xEF.toByte())
    val EVERYONE = ByteArray(8) { 0xFF.toByte() }
    const val TIMESTAMP = 1_764_590_400_000L

    fun header(
        version: Int,
        type: Int,
        timeToLive: Int,
        flags: Int,
        payloadLength: Int,
    ): ByteArray {
        val lengthBytes = if (version == 2) 4 else 2
        val buffer = ByteBuffer.allocate(12 + lengthBytes)
        buffer
            .put(version.toByte())
            .put(type.toByte())
            .put(timeToLive.toByte())
            .putLong(TIMESTAMP)
        buffer.put(flags.toByte())
        if (version == 2) buffer.putInt(payloadLength) else buffer.putShort(payloadLength.toShort())
        return buffer.array()
    }

    fun concat(vararg parts: ByteArray): ByteArray =
        ByteArrayOutputStream().apply { parts.forEach { write(it) } }.toByteArray()

    fun signature(): ByteArray = ByteArray(64) { 0x55 }

    /** A signed public message to everyone, version 1. */
    fun publicMessage(text: String): ByteArray {
        val payload = text.toByteArray(Charsets.UTF_8)
        return concat(header(1, 0x02, 7, 0x03, payload.size), SENDER, EVERYONE, payload, signature())
    }

    fun rawDeflate(data: ByteArray): ByteArray = deflate(data, withoutWrapper = true)

    fun zlibDeflate(data: ByteArray): ByteArray = deflate(data, withoutWrapper = false)

    private fun deflate(
        data: ByteArray,
        withoutWrapper: Boolean,
    ): ByteArray {
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, withoutWrapper)
        deflater.setInput(data)
        deflater.finish()
        val output = ByteArrayOutputStream()
        val chunk = ByteArray(1024)
        while (!deflater.finished()) output.write(chunk, 0, deflater.deflate(chunk))
        deflater.end()
        return output.toByteArray()
    }

    /** The pieces BitChat would send for a frame: identifier, index, total, original type and a slice. */
    fun fragmentPayloads(
        frame: ByteArray,
        originalType: Int,
        identifier: ByteArray = ByteArray(8) { it.toByte() },
        pieceSize: Int = 200,
    ): List<ByteArray> {
        val pieces = frame.toList().chunked(pieceSize)
        return pieces.mapIndexed { index, piece ->
            ByteBuffer
                .allocate(13 + piece.size)
                .put(identifier)
                .putShort(index.toShort())
                .putShort(pieces.size.toShort())
                .put(originalType.toByte())
                .put(piece.toByteArray())
                .array()
        }
    }
}
