package io.github.lifeofaitor.kitapagon.core.mesh

import java.security.SecureRandom
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Phones running a whole [MeshNode] each, joined by links that carry frames of a given size at most. */
private class SimulatedNodes {
    val scheduler = VirtualScheduler()
    private val random = Random(3)
    private val phones = mutableMapOf<String, Phone>()

    inner class Phone(
        val name: String,
        nickname: String,
    ) : MeshLinks,
        MeshNodeListener {
        val maxFrameSizes = mutableMapOf<String, Int>()
        val messages = mutableListOf<PublicMessage>()
        val framesSentTo = mutableMapOf<String, Int>()
        var peerChanges = 0
        val node =
            MeshNode(MeshIdentity.create(nickname, SecureRandom()), this, scheduler, random, { scheduler.now }, this)

        override fun current(): List<String> = maxFrameSizes.keys.toList()

        override fun maxFrameSize(link: String): Int = maxFrameSizes.getValue(link)

        override fun send(
            link: String,
            frame: ByteArray,
        ) {
            check(frame.size <= maxFrameSize(link)) { "A frame of ${frame.size} bytes does not fit the link." }
            framesSentTo[link] = (framesSentTo[link] ?: 0) + 1
            scheduler.schedule(TRANSIT_MILLIS) { phones.getValue(link).node.onFrameReceived(frame, name) }
        }

        override fun onPublicMessage(message: PublicMessage) {
            messages += message
        }

        override fun onPeersChanged() {
            peerChanges++
        }

        fun nearbyNicknames(): Set<String> = node.nearbyPeers().map { it.nickname }.toSet()
    }

    fun phone(
        name: String,
        nickname: String = name,
    ): Phone = phones.getOrPut(name) { Phone(name, nickname) }

    fun connect(
        first: String,
        second: String,
        maxFrameSize: Int = LARGE_LINK,
    ) {
        phone(first).maxFrameSizes[second] = maxFrameSize
        phone(second).maxFrameSizes[first] = maxFrameSize
        phone(first).node.onLinkConnected(second)
        phone(second).node.onLinkConnected(first)
        scheduler.runUntilIdle()
    }

    companion object {
        const val TRANSIT_MILLIS = 5L
        const val LARGE_LINK = 514
        const val IPHONE_LINK = 182
    }
}

class MeshNodeTest {
    private val mesh = SimulatedNodes()

    @Test
    fun twoPhonesThatConnectMeetAndReadEachOthersMessages() {
        val ana = mesh.phone("ana", "Ana")
        val luis = mesh.phone("luis", "Luis")

        mesh.connect("ana", "luis")
        val sent = assertNotNull(ana.node.sendPublicMessage("  Hay agua en la plaza  "))
        mesh.scheduler.runUntilIdle()

        assertEquals(setOf("Luis"), ana.nearbyNicknames())
        assertEquals(setOf("Ana"), luis.nearbyNicknames())
        assertEquals("Hay agua en la plaza", sent.text)
        assertEquals(listOf("Ana: Hay agua en la plaza"), luis.messages.map { "${it.nickname}: ${it.text}" })
        assertTrue(ana.messages.isEmpty())
    }

    @Test
    fun aPhoneTwoHopsAwayMeetsTheOtherThroughTheRelayAndReadsItsMessages() {
        val ana = mesh.phone("ana", "Ana")
        val marta = mesh.phone("marta", "Marta")
        mesh.connect("ana", "luis")
        mesh.connect("luis", "marta")

        ana.node.announce()
        mesh.scheduler.runUntilIdle()
        ana.node.sendPublicMessage("Hola")
        mesh.scheduler.runUntilIdle()

        assertTrue("Ana" in marta.nearbyNicknames())
        assertEquals(listOf("Hola"), marta.messages.map { it.text })
    }

    @Test
    fun evenTheAnnouncementCrossesALinkWhereItDoesNotFitInOneWrite() {
        val longNickname = "a".repeat(MeshIdentity.MAX_NICKNAME_BYTES)
        mesh.phone("ana", longNickname)
        val luis = mesh.phone("luis", "Luis")

        mesh.connect("ana", "luis", maxFrameSize = SimulatedNodes.IPHONE_LINK)

        assertEquals(setOf(longNickname), luis.nearbyNicknames())
    }

    @Test
    fun aLongMessageFromAnotherAppIsJoinedAndReadOnce() {
        mesh.phone("ana", "Ana")
        val luis = mesh.phone("luis", "Luis")
        mesh.connect("ana", "luis", maxFrameSize = SimulatedNodes.IPHONE_LINK)
        val identity = MeshIdentity.create("Remota", SecureRandom())
        val chat = PublicChat(identity, PeerDirectory { mesh.scheduler.now }) { mesh.scheduler.now }
        luis.node.onFrameReceived(PacketCodec.encode(chat.announcement()), "ana")
        val message = assertNotNull(chat.compose("Mensaje corto"))
        val frame = PacketCodec.encode(message)
        val fragments = assertNotNull(FragmentSplitter.split(message, frame, maxFrameSize = 120, Random(1)))

        fragments.forEach { luis.node.onFrameReceived(PacketCodec.encode(it), "ana") }
        luis.node.onFrameReceived(frame, "ana")

        assertEquals(listOf("Remota: Mensaje corto"), luis.messages.map { "${it.nickname}: ${it.text}" })
    }

    @Test
    fun fragmentsFromOnePhoneCannotCarryAnotherPhonesPacket() {
        mesh.phone("ana", "Ana")
        val luis = mesh.phone("luis", "Luis")
        mesh.connect("ana", "luis")
        val identity = MeshIdentity.create("Remota", SecureRandom())
        val chat = PublicChat(identity, PeerDirectory { mesh.scheduler.now }) { mesh.scheduler.now }
        luis.node.onFrameReceived(PacketCodec.encode(chat.announcement()), "ana")
        val message = assertNotNull(chat.compose("Mensaje corto"))
        val fragments = assertNotNull(FragmentSplitter.split(message, PacketCodec.encode(message), 120, Random(1)))
        val impostor = PeerId.of(ByteArray(8) { 0x66 })

        fragments
            .map { MeshPacket(it.header, impostor, it.recipient, it.route, it.body, null) }
            .forEach { luis.node.onFrameReceived(PacketCodec.encode(it), "ana") }

        assertTrue(luis.messages.isEmpty())
    }

    @Test
    fun aGoodbyeRemovesThePhoneFromTheNearbyList() {
        val ana = mesh.phone("ana", "Ana")
        val luis = mesh.phone("luis", "Luis")
        mesh.connect("ana", "luis")
        val changesBefore = luis.peerChanges

        ana.node.leave()
        mesh.scheduler.runUntilIdle()

        assertEquals(emptySet(), luis.nearbyNicknames())
        assertEquals(changesBefore + 1, luis.peerChanges)
    }

    @Test
    fun aPhoneNotHeardFromForThreeMinutesIsNoLongerNearby() {
        mesh.phone("ana", "Ana")
        val luis = mesh.phone("luis", "Luis")
        mesh.connect("ana", "luis")

        mesh.scheduler.schedule(3 * 60 * 1000L + 1) {}
        mesh.scheduler.runUntilIdle()

        assertEquals(emptySet(), luis.nearbyNicknames())
    }

    @Test
    fun anEmptyOrTooLongMessageIsNotSent() {
        val ana = mesh.phone("ana", "Ana")
        val luis = mesh.phone("luis", "Luis")
        mesh.connect("ana", "luis")

        assertNull(ana.node.sendPublicMessage("   "))
        assertNull(ana.node.sendPublicMessage("a".repeat(PublicChat.MAX_MESSAGE_BYTES + 1)))
        mesh.scheduler.runUntilIdle()

        assertTrue(luis.messages.isEmpty())
    }

    @Test
    fun theAnnouncementForANewLinkGoesOnlyToThatLink() {
        val ana = mesh.phone("ana", "Ana")
        mesh.connect("ana", "luis")
        val marta = mesh.phone("marta", "Marta")
        ana.maxFrameSizes["marta"] = SimulatedNodes.LARGE_LINK
        val framesToLuis = ana.framesSentTo["luis"]

        ana.node.onLinkConnected("marta")
        mesh.scheduler.runUntilIdle()

        assertEquals(setOf("Ana"), marta.nearbyNicknames())
        assertEquals(framesToLuis, ana.framesSentTo["luis"])
    }

    @Test
    fun itKnowsWhichPhoneIsOnEachLinkOnlyFromItsDirectAnnouncement() {
        val ana = mesh.phone("ana", "Ana")
        val luis = mesh.phone("luis", "Luis")
        val marta = mesh.phone("marta", "Marta")
        mesh.connect("ana", "luis")
        mesh.connect("luis", "marta")

        ana.node.announce()
        mesh.scheduler.runUntilIdle()

        assertEquals(luis.node.peerId, ana.node.peersOnLinks["luis"])
        assertEquals(luis.node.peerId, marta.node.peersOnLinks["luis"])
        luis.node.onLinkDisconnected("ana")
        assertNull(luis.node.peersOnLinks["ana"])
    }
}
