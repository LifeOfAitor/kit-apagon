package io.github.lifeofaitor.kitapagon.core.mesh

import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FragmentSplitterTest {
    private val frame = Frames.publicMessage("Mensaje largo. ".repeat(40))
    private val packet = assertNotNull(PacketCodec.decode(frame))

    private fun join(fragments: List<MeshPacket>): ByteArray? {
        val assembler = FragmentAssembler(setOf(MessageTypes.MESSAGE), { 0L })
        return fragments.map { assembler.add(it.sender, assertNotNull(Fragment.decode(it.body.wireBytes))) }.last()
    }

    @Test
    fun theFragmentsFitTheLinkAndJoinBackIntoTheSameFrame() {
        val fragments = assertNotNull(FragmentSplitter.split(packet, frame, maxFrameSize = 182, Random(1)))

        assertTrue(fragments.size > 1)
        fragments.forEach { assertTrue(PacketCodec.encode(it).size <= 182) }
        assertContentEquals(frame, join(fragments))
    }

    @Test
    fun eachFragmentKeepsTheSenderRecipientTimeAndHopsOfThePacketAndIsNotSigned() {
        val fragments = assertNotNull(FragmentSplitter.split(packet, frame, maxFrameSize = 182, Random(1)))

        fragments.forEach {
            assertEquals(MessageTypes.FRAGMENT, it.header.type)
            assertEquals(packet.sender, it.sender)
            assertEquals(packet.recipient, it.recipient)
            assertEquals(packet.header.timestampMillis, it.header.timestampMillis)
            assertEquals(packet.header.timeToLive, it.header.timeToLive)
            assertNull(it.signature)
        }
        assertEquals(1, fragments.map { assertNotNull(Fragment.decode(it.body.wireBytes)).identifierText }.toSet().size)
    }

    @Test
    fun aFragmentIsNeverSplitAgain() {
        val fragment = assertNotNull(FragmentSplitter.split(packet, frame, maxFrameSize = 182, Random(1))).first()

        assertNull(FragmentSplitter.split(fragment, PacketCodec.encode(fragment), maxFrameSize = 100, Random(1)))
    }

    @Test
    fun aLinkTooSmallForUsefulFragmentsIsNotUsed() {
        assertNull(FragmentSplitter.split(packet, frame, maxFrameSize = 20, Random(1)))
    }

    @Test
    fun noFragmentCarriesMoreDataThanTheAndroidAppAccepts() {
        val fragments = assertNotNull(FragmentSplitter.split(packet, frame, maxFrameSize = 514, Random(1)))

        fragments.forEach { assertTrue(assertNotNull(Fragment.decode(it.body.wireBytes)).size <= 469) }
    }

    @Test
    fun anyMessageSplitForAnyUsableLinkJoinsBack() =
        runTest {
            checkAll(Arb.string(1..2000), Arb.int(120..600)) { text, limit ->
                val original = Frames.publicMessage(text)
                val decoded = assertNotNull(PacketCodec.decode(original))

                val fragments = assertNotNull(FragmentSplitter.split(decoded, original, limit, Random(limit)))

                fragments.forEach { assertTrue(PacketCodec.encode(it).size <= limit) }
                assertContentEquals(original, join(fragments))
            }
        }
}
