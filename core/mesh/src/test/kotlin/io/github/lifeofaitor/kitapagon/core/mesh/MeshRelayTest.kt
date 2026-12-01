package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class MeshRelayTest {
    private val scheduler = VirtualScheduler()
    private val local = PeerId.of(ByteArray(8) { 0x0A })
    private val sent = mutableListOf<Pair<String, ByteArray>>()

    private fun relayWith(vararg linkNames: String) =
        MeshRelay(
            local,
            object : MeshLinks {
                override fun current() = linkNames.toList()

                override fun send(
                    link: String,
                    frame: ByteArray,
                ) {
                    sent += link to frame
                }
            },
            scheduler,
            Random(7),
        ) { scheduler.now }

    @Test
    fun relaysAPublicMessageWithOneHopLessAndOtherwiseTheSameBytes() {
        val relay = relayWith("in", "out")
        val frame = Frames.publicMessage("Hola")

        assertNotNull(relay.onFrameReceived(frame, "in"))
        scheduler.runUntilIdle()

        val (link, relayed) = sent.single()
        assertEquals("out", link)
        assertEquals(6, relayed[2].toInt())
        assertContentEquals(frame.copyOf().also { it[2] = 6 }, relayed)
    }

    @Test
    fun aCopyIsNotReadAgainNorRelayedAgain() {
        val relay = relayWith("a", "b", "c")
        val frame = Frames.publicMessage("Hola")

        assertNotNull(relay.onFrameReceived(frame, "a"))
        assertNull(relay.onFrameReceived(frame, "b"))
        scheduler.runUntilIdle()

        assertEquals(listOf("b", "c"), sent.map { it.first })
    }

    @Test
    fun aPacketForThisPhoneIsReadButNotRelayed() {
        val relay = relayWith("a", "b")
        val payload = byteArrayOf(1, 2, 3)
        val frame =
            Frames.concat(Frames.header(1, 0x11, 7, 0x01, payload.size), Frames.SENDER, local.toByteArray(), payload)

        assertNotNull(relay.onFrameReceived(frame, "a"))
        scheduler.runUntilIdle()

        assertEquals(emptyList(), sent)
    }

    @Test
    fun aHistoryRequestIsReadButNeverRelayed() {
        val relay = relayWith("a", "b")
        val frame = Frames.concat(Frames.header(1, 0x21, 7, 0, 2), Frames.SENDER, byteArrayOf(1, 2))

        assertNotNull(relay.onFrameReceived(frame, "a"))
        scheduler.runUntilIdle()

        assertEquals(emptyList(), sent)
    }

    @Test
    fun aRepeatedFragmentIsReadAndRelayedOnce() {
        val relay = relayWith("a", "b")
        val pieces = Frames.fragmentPayloads(Frames.publicMessage("x".repeat(500)), MessageTypes.MESSAGE)
        val frames =
            pieces.map { Frames.concat(Frames.header(1, MessageTypes.FRAGMENT, 7, 0, it.size), Frames.SENDER, it) }

        assertNotNull(relay.onFrameReceived(frames[0], "a"))
        assertNull(relay.onFrameReceived(frames[0], "a"))
        assertNotNull(relay.onFrameReceived(frames[1], "a"))
        scheduler.runUntilIdle()

        assertEquals(2, sent.size)
    }

    @Test
    fun ignoresFramesThatBreakTheProtocolAndItsOwnPacketsComingBack() {
        val relay = relayWith("a", "b")
        val own =
            MeshPacket(
                PacketHeader(1, MessageTypes.MESSAGE, 7, 1),
                local,
                PeerId.BROADCAST,
                emptyList(),
                PacketBody.Plain(byteArrayOf(1)),
                null,
            )

        relay.sendOwn(own)
        sent.clear()

        assertNull(relay.onFrameReceived(byteArrayOf(1, 2, 3), "a"))
        assertNull(relay.onFrameReceived(PacketCodec.encode(own), "a"))
        scheduler.runUntilIdle()
        assertEquals(emptyList(), sent)
    }

    @Test
    fun sendsItsOwnPacketsOnEveryLink() {
        val relay = relayWith("a", "b", "c")
        val own =
            MeshPacket(
                PacketHeader(1, MessageTypes.MESSAGE, 7, 1),
                local,
                PeerId.BROADCAST,
                emptyList(),
                PacketBody.Plain(byteArrayOf(1)),
                null,
            )

        relay.sendOwn(own)

        assertEquals(listOf("a", "b", "c"), sent.map { it.first })
    }
}
