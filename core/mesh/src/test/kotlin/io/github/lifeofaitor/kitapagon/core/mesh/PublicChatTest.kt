package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PublicChatTest {
    private var now = 1_764_590_400_000L
    private val alicesSigningKey = ByteArray(32) { 3 }
    private val alice = MeshIdentity.fromPrivateKeys("Ana", ByteArray(32) { 5 }, alicesSigningKey)
    private val bob = MeshIdentity.create("Bego")
    private val aliceChat = PublicChat(alice, PeerDirectory { now }) { now }
    private val bobDirectory = PeerDirectory { now }
    private val bobChat = PublicChat(bob, bobDirectory) { now }

    private fun bobHearsAlice() {
        bobDirectory.onAnnouncement(aliceChat.announcement())
    }

    @Test
    fun aMessageFromAPhoneThatAnnouncedItselfIsReadWithItsNickname() {
        bobHearsAlice()
        val packet = assertNotNull(aliceChat.compose("Necesito agua en el portal 3"))

        val message = assertNotNull(bobChat.read(PacketCodec.decode(PacketCodec.encode(packet))!!))

        assertEquals("Ana", message.nickname)
        assertEquals("Necesito agua en el portal 3", message.text)
        assertEquals(alice.peerId, message.sender)
        assertEquals(now, message.timestampMillis)
    }

    // BitChat for iPhone leaves the recipient out of its public messages instead of writing the broadcast one.
    @Test
    fun aSignedMessageWithoutRecipientIsAMessageToEveryone() {
        bobHearsAlice()
        val header = PacketHeader(1, MessageTypes.MESSAGE, 7, now)
        val body = PacketBody.Plain("hola desde el iPhone".toByteArray())
        val fromIphone = alice.sign(MeshPacket(header, alice.peerId, null, emptyList(), body, null))

        val message = assertNotNull(bobChat.read(PacketCodec.decode(PacketCodec.encode(fromIphone))!!))

        assertEquals("hola desde el iPhone", message.text)
        assertEquals("Ana", message.nickname)
    }

    @Test
    fun aMessageFromAPhoneThatHasNotAnnouncedItselfIsNotShown() {
        assertNull(bobChat.read(aliceChat.compose("Hola")!!))
    }

    @Test
    fun aChangedTextOrAnotherSignerIsNotShown() {
        bobHearsAlice()
        val original = aliceChat.compose("Hola")!!
        val otherText = PacketBody.Plain("Adiós".toByteArray())
        val changed =
            MeshPacket(original.header, alice.peerId, PeerId.BROADCAST, emptyList(), otherText, original.signature)
        val signedByBob =
            bob.sign(MeshPacket(original.header, alice.peerId, PeerId.BROADCAST, emptyList(), original.body, null))

        assertNull(bobChat.read(changed))
        assertNull(bobChat.read(signedByBob))
    }

    @Test
    fun aMessageOlderThanSixHoursOrFromTheFutureIsNotShown() {
        bobHearsAlice()
        val written = aliceChat.compose("Hola")!!
        now += 6 * 60 * 60 * 1000 + 1
        assertNull(bobChat.read(written))

        now -= 6 * 60 * 60 * 1000 + 1
        bobHearsAlice()
        val fromTheFuture = PublicChat(alice, PeerDirectory { now }) { now + 10 * 60 * 1000 + 1 }.compose("Hola")!!
        assertNull(bobChat.read(fromTheFuture))
    }

    @Test
    fun aDirectedPacketOrInvalidTextIsNotAPublicMessage() {
        bobHearsAlice()
        val written = aliceChat.compose("Hola")!!
        val directed = alice.sign(MeshPacket(written.header, alice.peerId, bob.peerId, emptyList(), written.body, null))
        val invalidText = PacketBody.Plain(byteArrayOf(-1))
        val notUtf8 =
            alice.sign(
                MeshPacket(written.header, alice.peerId, PeerId.BROADCAST, emptyList(), invalidText, null),
            )

        assertNull(bobChat.read(directed))
        assertNull(bobChat.read(notUtf8))
    }

    @Test
    fun writesMessagesOfUpTo99BytesAndNothingEmpty() {
        assertNotNull(aliceChat.compose("a".repeat(99)))
        assertNull(aliceChat.compose("a".repeat(100)))
        assertNull(aliceChat.compose("ñ".repeat(50)))
        assertNull(aliceChat.compose("   "))
    }

    // BitChat for Android pads some sizes differently from iOS; its signatures must be accepted too.
    @Test
    fun acceptsALongMessageSignedTheWayBitChatForAndroidPadsIt() {
        bobHearsAlice()
        val text = "a".repeat(215)
        val header = PacketHeader(1, MessageTypes.MESSAGE, 7, now)
        val body = PacketBody.Plain(text.toByteArray())
        val unsigned = MeshPacket(header, alice.peerId, PeerId.BROADCAST, emptyList(), body, null)
        val androidPreimage = PacketCodec.encode(unsigned.unsigned(), PaddingRule.ANDROID)

        val message = bobChat.read(unsigned.withSignature(Ed25519.sign(alicesSigningKey, androidPreimage)))

        assertEquals(text, message?.text)
    }
}
