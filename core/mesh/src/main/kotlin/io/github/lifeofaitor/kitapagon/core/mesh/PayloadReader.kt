package io.github.lifeofaitor.kitapagon.core.mesh

import java.util.zip.DataFormatException
import java.util.zip.Inflater

/**
 * The payload of a packet that this app reads, expanded if it travelled compressed. Packets that are only
 * relayed are never expanded, so a compressed frame costs nothing unless it is meant to be read.
 */
object PayloadReader {
    /** The payload, or null if its compressed data does not expand to exactly the size it declares. */
    fun payloadOf(packet: MeshPacket): ByteArray? =
        when (val body = packet.body) {
            is PacketBody.Plain -> body.wireBytes.copyOf()
            is PacketBody.Compressed -> expand(body)
        }

    // iOS writes raw DEFLATE (COMPRESSION_ZLIB) and so does the Android app, which also accepts the zlib wrapper
    // from older versions; both are tried, each one bounded by the declared size.
    private fun expand(body: PacketBody.Compressed): ByteArray? =
        inflateExactly(body, withoutWrapper = true) ?: inflateExactly(body, withoutWrapper = false)

    private fun inflateExactly(
        body: PacketBody.Compressed,
        withoutWrapper: Boolean,
    ): ByteArray? {
        val inflater = Inflater(withoutWrapper)
        return try {
            // The extra byte is the dummy input that java.util.zip asks for when inflating raw DEFLATE.
            inflater.setInput(if (withoutWrapper) body.wireBytes + 0 else body.wireBytes)
            val output = ByteArray(body.expandedSize)
            val produced = fill(inflater, output)
            output.takeIf { produced == body.expandedSize && inflater.finished() }
        } catch (expectedForCorruptData: DataFormatException) {
            null
        } finally {
            inflater.end()
        }
    }

    private fun fill(
        inflater: Inflater,
        output: ByteArray,
    ): Int {
        var produced = 0
        while (produced < output.size && !inflater.finished()) {
            val count = inflater.inflate(output, produced, output.size - produced)
            if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) break
            produced += count
        }
        return produced
    }
}
