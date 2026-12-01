package io.github.lifeofaitor.kitapagon.core.mesh

import io.github.lifeofaitor.kitapagon.core.mesh.Frames.EVERYONE
import io.github.lifeofaitor.kitapagon.core.mesh.Frames.SENDER
import io.github.lifeofaitor.kitapagon.core.mesh.Frames.TIMESTAMP
import io.github.lifeofaitor.kitapagon.core.mesh.Frames.concat
import io.github.lifeofaitor.kitapagon.core.mesh.Frames.header
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PacketCodecTest {
    @Test
    fun readsASignedPublicMessageWrittenFromTheSpecification() {
        val frame = Frames.publicMessage("Hola")

        val packet = assertNotNull(PacketCodec.decode(frame))

        assertEquals(1, packet.header.version)
        assertEquals(MessageTypes.MESSAGE, packet.header.type)
        assertEquals(7, packet.header.timeToLive)
        assertEquals(TIMESTAMP, packet.header.timestampMillis)
        assertEquals(PeerId.of(SENDER), packet.sender)
        assertEquals(PeerId.BROADCAST, packet.recipient)
        assertEquals(emptyList(), packet.route)
        assertContentEquals("Hola".toByteArray(), packet.body.wireBytes)
        assertContentEquals(Frames.signature(), packet.signature)
        assertContentEquals(frame, PacketCodec.encode(packet))
    }

    @Test
    fun readsAVersionTwoPacketWithItsRouteAndTheSyncMark() {
        val hop = ByteArray(8) { 0x22 }
        val payload = byteArrayOf(1, 2, 3)
        val flags = 0x01 or 0x08 or 0x10
        val frame = concat(header(2, 0x11, 5, flags, payload.size), SENDER, EVERYONE, byteArrayOf(1), hop, payload)

        val packet = assertNotNull(PacketCodec.decode(frame))

        assertEquals(2, packet.header.version)
        assertEquals(listOf(PeerId.of(hop)), packet.route)
        assertTrue(packet.header.isSyncResponse)
        assertNull(packet.signature)
        assertContentEquals(frame, PacketCodec.encode(packet))
    }

    @Test
    fun anAnnouncementHasNoRecipient() {
        val payload = byteArrayOf(1, 1, 0x41)
        val frame = concat(header(1, 0x01, 7, 0, payload.size), SENDER, payload)

        val packet = assertNotNull(PacketCodec.decode(frame))

        assertNull(packet.recipient)
        assertContentEquals(frame, PacketCodec.encode(packet))
    }

    @Test
    fun keepsACompressedPayloadAsItTravelledAndExpandsItOnlyWhenRead() {
        val text = "Necesitamos agua en el portal 3. ".repeat(10).toByteArray()
        val compressed = Frames.rawDeflate(text)
        val sizeField = byteArrayOf((text.size shr 8).toByte(), text.size.toByte())
        val frame =
            concat(header(1, 0x02, 7, 0x01 or 0x04, 2 + compressed.size), SENDER, EVERYONE, sizeField, compressed)

        val packet = assertNotNull(PacketCodec.decode(frame))

        val body = assertIs<PacketBody.Compressed>(packet.body)
        assertContentEquals(compressed, body.wireBytes)
        assertContentEquals(text, PayloadReader.payloadOf(packet))
        assertContentEquals(frame, PacketCodec.encode(packet))
    }

    @Test
    fun ignoresPaddingAfterThePacket() {
        val frame = Frames.publicMessage("Hola")

        val packet = assertNotNull(PacketCodec.decode(PaddingRule.IOS.pad(frame)))

        assertContentEquals(frame, PacketCodec.encode(packet))
    }

    @Test
    fun rejectsEveryFrameCutShort() {
        val frame = Frames.publicMessage("Hola")

        (0 until frame.size).forEach { length ->
            assertNull(PacketCodec.decode(frame.copyOf(length)), "length $length")
        }
    }

    @Test
    fun rejectsAnUnknownVersion() {
        val frame = Frames.publicMessage("Hola").also { it[0] = 3 }

        assertNull(PacketCodec.decode(frame))
    }

    @Test
    fun rejectsAPayloadOverTheLimitOfItsType() {
        val announcement = ByteArray(4 * 1024 + 1)
        val frame = concat(header(1, 0x01, 7, 0, announcement.size), SENDER, announcement)

        assertNull(PacketCodec.decode(frame))
    }

    // BitChat for Android once allocated whatever size a compressed packet claimed: 30 bytes could ask for 2 GiB.
    @Test
    fun rejectsACompressedPayloadThatClaimsToExpandBeyondTheLimitsBeforeAllocatingIt() {
        val tooBig = concat(header(2, 0x02, 7, 0x04, 4 + 10), SENDER, byteArrayOf(0x7F, -1, -1, -1), ByteArray(10))
        val beyondDeflate = concat(header(1, 0x02, 7, 0x04, 2 + 10), SENDER, byteArrayOf(0x7F, -1), ByteArray(10))
        val nothingToExpand = concat(header(1, 0x02, 7, 0x04, 2), SENDER, byteArrayOf(0, 10))

        assertNull(PacketCodec.decode(tooBig))
        assertNull(PacketCodec.decode(beyondDeflate))
        assertNull(PacketCodec.decode(nothingToExpand))
    }

    @Test
    fun aVersionOnePacketCannotCarryMoreThanItsLengthFieldHolds() {
        val packet = assertNotNull(PacketCodec.decode(Frames.publicMessage("Hola")))
        val body = PacketBody.Plain(ByteArray(70_000))
        val oversized = MeshPacket(PacketHeader(1, 0x02, 7, TIMESTAMP), packet.sender, null, emptyList(), body, null)

        assertFailsWith<IllegalArgumentException> { PacketCodec.encode(oversized) }
    }
}
