package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MeshRelayTest {
    private val scheduler = VirtualScheduler()
    private val local = PeerId.of(ByteArray(8) { 0x0A })
    private val sent = mutableListOf<Pair<String, ByteArray>>()

    private val maxFrameSizes = mutableMapOf<String, Int>()

    private fun relayWith(vararg linkNames: String) =
        MeshRelay(
            local,
            object : MeshLinks {
                override fun current() = linkNames.toList()

                override fun maxFrameSize(link: String) = maxFrameSizes[link] ?: LARGE_LINK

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

    @Test
    fun aRelayedFrameTooBigForALinkGoesOutInFragmentsThatFitIt() {
        val relay = relayWith("in", "small", "large")
        maxFrameSizes["small"] = 182
        val frame = Frames.publicMessage("Mensaje largo. ".repeat(20))

        relay.onFrameReceived(frame, "in")
        scheduler.runUntilIdle()

        val small = sent.filter { it.first == "small" }.map { it.second }
        assertTrue(small.size > 1)
        small.forEach { assertTrue(it.size <= 182) }
        val whole = sent.single { it.first == "large" }.second
        assertContentEquals(frame.copyOf().also { it[2] = whole[2] }, whole)
        assertContentEquals(whole, join(small))
    }

    @Test
    fun theEchoesOfTheFragmentsItMadeAreNotRelayedAgain() {
        val relay = relayWith("in", "small")
        maxFrameSizes["small"] = 182
        relay.onFrameReceived(Frames.publicMessage("Mensaje largo. ".repeat(20)), "in")
        scheduler.runUntilIdle()
        val fragments = sent.map { it.second }
        sent.clear()

        fragments.forEach { assertNull(relay.onFrameReceived(it, "in")) }
        scheduler.runUntilIdle()

        assertTrue(sent.isEmpty())
    }

    @Test
    fun itsOwnPacketCanGoToASingleLink() {
        val relay = relayWith("a", "b")
        val packet = assertNotNull(PacketCodec.decode(Frames.publicMessage("Hola")))

        relay.sendOwn(packet, toLinks = listOf("b"))

        assertEquals(listOf("b"), sent.map { it.first })
    }

    @Test
    fun aJoinedPacketIsReadOnceAndNeverRelayed() {
        val relay = relayWith("a", "b")
        val frame = Frames.publicMessage("Hola")
        val packet = assertNotNull(PacketCodec.decode(frame))

        assertTrue(relay.isFirstJoined(packet))
        assertFalse(relay.isFirstJoined(packet))
        assertNull(relay.onFrameReceived(frame, "a"))
        scheduler.runUntilIdle()

        assertTrue(sent.isEmpty())
    }

    private fun join(frames: List<ByteArray>): ByteArray? {
        val assembler = FragmentAssembler(setOf(MessageTypes.MESSAGE), { 0L })
        return frames
            .map { assertNotNull(PacketCodec.decode(it)) }
            .map { assembler.add(it.sender, assertNotNull(Fragment.decode(it.body.wireBytes))) }
            .last()
    }

    private companion object {
        const val LARGE_LINK = 514
    }
}
