package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.mesh.RadioConditions
import io.github.lifeofaitor.kitapagon.core.mesh.RadioProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionPlannerTest {
    private var now = 0L
    private val planner = ConnectionPlanner { now }
    private val balanced = RadioProfile.of(RadioConditions(80, isCharging = false, isAppOpen = true, false))
    private val noLinks = LinkSnapshot(emptySet(), emptySet())
    private val peer = PeerId.of(ByteArray(8) { 0x11 })

    private fun phone(
        address: String = "AA",
        peerId: PeerId? = null,
        signalDbm: Int = -60,
    ) = FoundPhone(address, peerId, signalDbm)

    @Test
    fun connectsToANewPhoneWithAGoodSignal() {
        assertTrue(planner.shouldConnect(phone(), noLinks, balanced))
    }

    @Test
    fun neverConnectsTwiceToTheSamePhoneWhateverTheDirection() {
        assertFalse(planner.shouldConnect(phone(address = "AA"), LinkSnapshot(setOf("AA"), emptySet()), balanced))
        assertFalse(
            planner.shouldConnect(
                phone(address = "BB", peerId = peer),
                LinkSnapshot(setOf("CC"), setOf(peer)),
                balanced,
            ),
        )
    }

    @Test
    fun ignoresASignalTooWeakForTheRadioMode() {
        assertFalse(planner.shouldConnect(phone(signalDbm = -86), noLinks, balanced))
        assertTrue(planner.shouldConnect(phone(signalDbm = -85), noLinks, balanced))
    }

    @Test
    fun stopsAtTheLinksOfTheProfile() {
        val full = LinkSnapshot((1..8).map { "L$it" }.toSet(), emptySet())

        assertFalse(planner.shouldConnect(phone(), full, balanced))
    }

    @Test
    fun triesThreeTimesFiveSecondsApartThenRests() {
        val answers =
            listOf(0L, 1_000L, 5_001L, 10_002L, 15_003L, 25_004L).map {
                now = it
                planner.shouldConnect(phone(), noLinks, balanced)
            }

        assertEquals(listOf(true, false, true, true, false, true), answers)
    }

    @Test
    fun aLinkedPhoneStartsAgainFromZeroAttempts() {
        planner.shouldConnect(phone(), noLinks, balanced)
        now = 5_001
        planner.shouldConnect(phone(), noLinks, balanced)

        planner.onLinked("AA")

        assertTrue(planner.shouldConnect(phone(), noLinks, balanced))
    }
}

class LinkWriteQueueTest {
    private fun frame(byte: Int) = byteArrayOf(byte.toByte())

    @Test
    fun theFirstFrameIsWrittenAtOnceAndTheOthersWaitTheirTurn() {
        val queue = LinkWriteQueue()

        val first = queue.add(frame(1))
        val second = queue.add(frame(2))
        queue.add(frame(3))

        assertEquals(1, first?.single()?.toInt())
        assertNull(second)
        assertEquals(2, queue.finished()?.single()?.toInt())
        assertEquals(3, queue.finished()?.single()?.toInt())
        assertNull(queue.finished())
        assertEquals(4, queue.add(frame(4))?.single()?.toInt())
    }

    @Test
    fun aFullQueueRefusesNewFrames() {
        val queue = LinkWriteQueue(capacity = 1)
        queue.add(frame(1))
        queue.add(frame(2))

        queue.add(frame(3))

        assertEquals(2, queue.finished()?.single()?.toInt())
        assertNull(queue.finished())
    }
}
