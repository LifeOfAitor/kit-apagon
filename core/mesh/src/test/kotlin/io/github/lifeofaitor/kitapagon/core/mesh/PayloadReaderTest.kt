package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNull

class PayloadReaderTest {
    private val text = "Hay un herido en la plaza mayor, traed el botiquín. ".repeat(8).toByteArray()

    @Test
    fun aPlainPayloadIsReturnedAsACopy() {
        val packet = packetWith(PacketBody.Plain(byteArrayOf(1, 2, 3)))

        val payload = PayloadReader.payloadOf(packet)

        assertContentEquals(byteArrayOf(1, 2, 3), payload)
        payload!![0] = 9
        assertContentEquals(byteArrayOf(1, 2, 3), packet.body.wireBytes)
    }

    @Test
    fun expandsRawDeflateAsBothAppsWriteItAndTheOlderZlibWrapper() {
        val raw = packetWith(PacketBody.Compressed(Frames.rawDeflate(text), text.size))
        val wrapped = packetWith(PacketBody.Compressed(Frames.zlibDeflate(text), text.size))

        assertContentEquals(text, PayloadReader.payloadOf(raw))
        assertContentEquals(text, PayloadReader.payloadOf(wrapped))
    }

    @Test
    fun rejectsDataThatDoesNotExpandToExactlyTheDeclaredSize() {
        val compressed = Frames.rawDeflate(text)

        assertNull(PayloadReader.payloadOf(packetWith(PacketBody.Compressed(compressed, text.size - 1))))
        assertNull(PayloadReader.payloadOf(packetWith(PacketBody.Compressed(compressed, text.size + 1))))
        assertNull(PayloadReader.payloadOf(packetWith(PacketBody.Compressed(ByteArray(20) { 0x7F }, 100))))
        assertNull(PayloadReader.payloadOf(packetWith(PacketBody.Compressed(compressed.copyOf(10), text.size))))
    }

    private fun packetWith(body: PacketBody) =
        MeshPacket(
            header = PacketHeader(1, MessageTypes.MESSAGE, 7, Frames.TIMESTAMP),
            sender = PeerId.of(Frames.SENDER),
            recipient = null,
            route = emptyList(),
            body = body,
            signature = null,
        )
}
