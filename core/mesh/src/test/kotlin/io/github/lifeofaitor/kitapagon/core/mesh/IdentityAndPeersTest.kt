package io.github.lifeofaitor.kitapagon.core.mesh

import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IdentityAndPeersTest {
    private var now = 1_764_590_400_000L
    private val alice = MeshIdentity.create("Ana")
    private val bob = MeshIdentity.create("Bego")
    private val aliceChat = PublicChat(alice, PeerDirectory { now }) { now }
    private val directory = PeerDirectory { now }

    @Test
    fun thePeerIdentifierComesFromTheNoiseKeyAndTheAnnouncementCarriesBothKeys() {
        val noisePrivateKey = hex("77076d0a7318a57d3c16c17251b26645df4c2f87ebc0992ab177fba51db92c2a")
        val identity = MeshIdentity.fromPrivateKeys("Ana", noisePrivateKey, ByteArray(32) { 1 })

        val noisePublicKey = hex("8520f0098930a754748b7ddcb43ef75a0dbf3a0d26381af4eba4a98eaa9b4e6a")
        val expectedId = MessageDigest.getInstance("SHA-256").digest(noisePublicKey).copyOf(8)
        assertEquals(PeerId.of(expectedId), identity.peerId)
        assertContentEquals(noisePublicKey, identity.announcement().noisePublicKey)
        assertContentEquals(Ed25519.publicKeyOf(ByteArray(32) { 1 }), identity.announcement().signingPublicKey)
    }

    @Test
    fun eachSessionHasANewIdentityAndNeverPrintsItsKeys() {
        assertNotEquals(alice.peerId, MeshIdentity.create("Ana").peerId)
        assertEquals("MeshIdentity(${alice.peerId})", alice.toString())
    }

    @Test
    fun aNicknameCannotBeEmptyOrLongerThanTheAnnouncementAllows() {
        assertFailsWith<IllegalArgumentException> { MeshIdentity.create(" ") }
        assertFailsWith<IllegalArgumentException> { MeshIdentity.create("a".repeat(30)) }
        assertEquals(
            29,
            MeshIdentity
                .create("ñ".repeat(14) + "a")
                .nickname
                .toByteArray()
                .size,
        )
    }

    @Test
    fun aSignedAnnouncementIsAcceptedAndItsPhoneRemembered() {
        val peer = assertNotNull(directory.onAnnouncement(aliceChat.announcement()))

        assertEquals(alice.peerId, peer.peerId)
        assertEquals("Ana", peer.nickname)
        assertEquals(listOf(alice.peerId), directory.seenWithin(60_000).map { it.peerId })
    }

    @Test
    fun anAnnouncementCanTravelThroughTheMeshAndStillBeAccepted() {
        val frame = PacketCodec.encode(aliceChat.announcement())
        val relayed = assertNotNull(PacketCodec.decode(PacketCodec.withTimeToLive(frame, 3)))

        assertNotNull(directory.onAnnouncement(relayed))
    }

    @Test
    fun rejectsAnAnnouncementThatIsTooOldOrSignedByAnotherKeyOrForAnotherIdentifier() {
        val old = aliceChat.announcement()
        now += 10 * 60 * 1000 + 1
        assertNull(directory.onAnnouncement(old))

        val unsigned = aliceChat.announcement().let { PacketCodec.decode(PacketCodec.encode(it))!! }
        val signedByBob = bob.sign(MeshPacket(unsigned.header, alice.peerId, null, emptyList(), unsigned.body, null))
        assertNull(directory.onAnnouncement(signedByBob))

        val wrongSender = MeshPacket(unsigned.header, bob.peerId, null, emptyList(), unsigned.body, null)
        assertNull(directory.onAnnouncement(bob.sign(wrongSender)))
    }

    // Someone who copies a phone's Noise key gets its identifier, but not the right to replace its signing key.
    @Test
    fun theFirstSigningKeySeenForAnIdentifierIsKept() {
        directory.onAnnouncement(aliceChat.announcement())
        val impostorAnnouncement =
            IdentityAnnouncement("Ana", alice.announcement().noisePublicKey, bob.announcement().signingPublicKey)
        val impostor =
            bob.sign(
                MeshPacket(
                    PacketHeader(1, MessageTypes.ANNOUNCE, 7, now),
                    alice.peerId,
                    null,
                    emptyList(),
                    PacketBody.Plain(impostorAnnouncement.encode()),
                    null,
                ),
            )

        assertNull(directory.onAnnouncement(impostor))
        assertTrue(PacketSignatures.isSignedBy(aliceChat.leave(), directory.peer(alice.peerId)!!.signingPublicKey))
    }

    @Test
    fun aSignedGoodbyeForgetsThePhoneAndAnUnsignedOneDoesNot() {
        directory.onAnnouncement(aliceChat.announcement())
        val goodbye = aliceChat.leave()

        assertFalse(
            directory.onLeave(MeshPacket(goodbye.header, goodbye.sender, null, emptyList(), goodbye.body, null)),
        )
        assertNotNull(directory.peer(alice.peerId))

        assertTrue(directory.onLeave(goodbye))
        assertNull(directory.peer(alice.peerId))
    }

    @Test
    fun onlyPhonesHeardRecentlyAreListedTheMostRecentFirst() {
        directory.onAnnouncement(aliceChat.announcement())
        now += 30_000
        directory.onAnnouncement(PublicChat(bob, PeerDirectory { now }) { now }.announcement())

        assertEquals(listOf(bob.peerId, alice.peerId), directory.seenWithin(60_000).map { it.peerId })
        assertEquals(listOf(bob.peerId), directory.seenWithin(10_000).map { it.peerId })
        assertFalse(directory.seenWithin(10_000).any { it.peerId == alice.peerId })
    }
}
