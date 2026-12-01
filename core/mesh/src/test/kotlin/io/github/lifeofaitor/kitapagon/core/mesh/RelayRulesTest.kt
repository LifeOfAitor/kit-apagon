package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RelayRulesTest {
    private val local = PeerId.of(ByteArray(8) { 0x0A })
    private val other = PeerId.of(ByteArray(8) { 0x0B })

    private fun packet(
        type: Int,
        timeToLive: Int = 7,
        recipient: PeerId? = PeerId.BROADCAST,
        sender: PeerId = other,
        payload: ByteArray = byteArrayOf(1),
    ) = MeshPacket(
        PacketHeader(1, type, timeToLive, 1_000),
        sender,
        recipient,
        emptyList(),
        PacketBody.Plain(payload),
        null,
    )

    @Test
    fun aMessageInAThinChainKeepsItsWholeDepthAndGoesQuickly() {
        assertEquals(RelayDecision(6, 10..40), RelayRule.decide(packet(MessageTypes.MESSAGE), local, degree = 2))
    }

    @Test
    fun aMessageInAMediumMeshKeepsAtMostSixHopsAndAnAnnouncementSeven() {
        assertEquals(RelayDecision(5, 60..150), RelayRule.decide(packet(MessageTypes.MESSAGE), local, degree = 4))
        assertEquals(
            RelayDecision(6, 60..150),
            RelayRule.decide(packet(MessageTypes.ANNOUNCE, recipient = null), local, 4),
        )
    }

    @Test
    fun aDenseMeshKeepsAtMostFiveHopsAndWaitsLonger() {
        assertEquals(RelayDecision(4, 80..180), RelayRule.decide(packet(MessageTypes.MESSAGE), local, degree = 6))
        assertEquals(RelayDecision(4, 100..220), RelayRule.decide(packet(MessageTypes.MESSAGE), local, degree = 12))
        assertEquals(
            RelayDecision(1, 80..180),
            RelayRule.decide(packet(MessageTypes.MESSAGE, timeToLive = 2), local, 6),
        )
    }

    @Test
    fun aHopCountAboveSevenIsCappedAtSeven() {
        assertEquals(6, RelayRule.decide(packet(MessageTypes.MESSAGE, timeToLive = 200), local, degree = 1)?.timeToLive)
    }

    @Test
    fun handshakesAndDirectedPacketsAlwaysGoOnQuickly() {
        val directed = packet(0x11, recipient = other)

        assertEquals(RelayDecision(6, 10..35), RelayRule.decide(packet(0x10, recipient = other), local, degree = 12))
        assertEquals(RelayDecision(6, 20..60), RelayRule.decide(directed, local, degree = 12))
        assertEquals(
            RelayDecision(6, 20..60),
            RelayRule.decide(packet(MessageTypes.FRAGMENT, recipient = other), local, 12),
        )
    }

    @Test
    fun fragmentsAndVoiceGoQuicklyWithFiveHopsInADenseMesh() {
        assertEquals(
            RelayDecision(6, 8..25),
            RelayRule.decide(packet(MessageTypes.FRAGMENT, recipient = null), local, 3),
        )
        assertEquals(RelayDecision(4, 8..25), RelayRule.decide(packet(0x29), local, degree = 6))
    }

    @Test
    fun nothingIsRelayedWithoutHopsLeftFromThisPhoneForThisPhoneOrAskingForHistory() {
        assertNull(RelayRule.decide(packet(MessageTypes.MESSAGE, timeToLive = 1), local, 2))
        assertNull(RelayRule.decide(packet(MessageTypes.MESSAGE, sender = local), local, 2))
        assertNull(RelayRule.decide(packet(0x11, recipient = local), local, 2))
        assertNull(RelayRule.decide(packet(0x21), local, 2))
    }

    @Test
    fun aCopyIsRecognisedButAnotherPacketInTheSameMillisecondIsNot() {
        var now = 0L
        val filter = DuplicateFilter({ now })

        assertTrue(filter.firstTime(packet(MessageTypes.MESSAGE)))
        assertFalse(filter.firstTime(packet(MessageTypes.MESSAGE)))
        assertTrue(filter.firstTime(packet(MessageTypes.MESSAGE, payload = byteArrayOf(2))))
        now += 5 * 60 * 1000 + 1
        assertTrue(filter.firstTime(packet(MessageTypes.MESSAGE)))
    }

    @Test
    fun forgetsTheOldestPacketWhenItRemembersTooMany() {
        val filter = DuplicateFilter({ 0L }, maxEntries = 2)
        val first = packet(MessageTypes.MESSAGE, payload = byteArrayOf(1))

        filter.firstTime(first)
        filter.firstTime(packet(MessageTypes.MESSAGE, payload = byteArrayOf(2)))
        filter.firstTime(packet(MessageTypes.MESSAGE, payload = byteArrayOf(3)))

        assertTrue(filter.firstTime(first))
        assertNotEquals(DuplicateFilter.keyOf(first), DuplicateFilter.keyOf(packet(MessageTypes.LEAVE)))
    }
}
