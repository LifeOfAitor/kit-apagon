package io.github.lifeofaitor.kitapagon.core.mesh

import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.HAS_RECIPIENT
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.HAS_ROUTE
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.HAS_SIGNATURE
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.IS_COMPRESSED
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.IS_SYNC_RESPONSE
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.MAX_ROUTE_LENGTH
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.VERSION_2
import io.github.lifeofaitor.kitapagon.core.mesh.FrameLayout.lengthFieldBytes
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

/** Writes a [MeshPacket] as a frame, field by field, in the order [FrameParser] reads it. */
internal object FrameComposer {
    fun compose(packet: MeshPacket): ByteArray {
        val header = packet.header
        require(FrameLayout.isKnownVersion(header.version)) { "Unknown version ${header.version}." }
        val output = ByteArrayOutputStream()
        output.write(header.version)
        output.write(header.type)
        output.write(header.timeToLive)
        output.write(ByteBuffer.allocate(Long.SIZE_BYTES).putLong(header.timestampMillis).array())
        output.write(flagsOf(packet))
        writeLength(output, header.version, bodyLength(packet))
        output.write(packet.sender.toByteArray())
        packet.recipient?.let { output.write(it.toByteArray()) }
        if (packet.hasRoute()) writeRoute(output, packet.route)
        writeBody(output, packet)
        packet.signature?.let { output.write(it) }
        return output.toByteArray()
    }

    private fun flagsOf(packet: MeshPacket): Int =
        listOfNotNull(
            HAS_RECIPIENT.takeIf { packet.recipient != null },
            HAS_SIGNATURE.takeIf { packet.signature != null },
            IS_COMPRESSED.takeIf { packet.body is PacketBody.Compressed },
            HAS_ROUTE.takeIf { packet.hasRoute() },
            IS_SYNC_RESPONSE.takeIf { packet.header.isSyncResponse },
        ).fold(0) { flags, flag -> flags or flag }

    private fun bodyLength(packet: MeshPacket): Int {
        val body = packet.body
        val sizeField = if (body is PacketBody.Compressed) lengthFieldBytes(packet.header.version) else 0
        return sizeField + body.wireBytes.size
    }

    private fun writeRoute(
        output: ByteArrayOutputStream,
        route: List<PeerId>,
    ) {
        require(route.size <= MAX_ROUTE_LENGTH) { "A route has at most $MAX_ROUTE_LENGTH hops." }
        output.write(route.size)
        route.forEach { output.write(it.toByteArray()) }
    }

    private fun writeBody(
        output: ByteArrayOutputStream,
        packet: MeshPacket,
    ) {
        val body = packet.body
        if (body is PacketBody.Compressed) writeLength(output, packet.header.version, body.expandedSize)
        output.write(body.wireBytes)
    }

    private fun writeLength(
        output: ByteArrayOutputStream,
        version: Int,
        length: Int,
    ) {
        if (version == VERSION_2) {
            output.write(ByteBuffer.allocate(Int.SIZE_BYTES).putInt(length).array())
        } else {
            require(length <= UShort.MAX_VALUE.toInt()) { "A version 1 payload has at most 65535 bytes." }
            output.write(ByteBuffer.allocate(Short.SIZE_BYTES).putShort(length.toShort()).array())
        }
    }

    private fun MeshPacket.hasRoute(): Boolean = header.version == VERSION_2 && route.isNotEmpty()
}
