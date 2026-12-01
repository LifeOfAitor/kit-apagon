package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class PeerIdTest {
    @Test
    fun isTheFirstEightBytesOfTheSha256OfTheNoiseKey() {
        // SHA-256 of 32 zero bytes is 66687aadf862bd776c8fc18b8e9f8e20089714856ee233b3902a591d0d5f2925.
        assertEquals("66687aadf862bd77", PeerId.ofNoisePublicKey(ByteArray(32)).toString())
    }

    @Test
    fun broadcastIsAllBitsSet() {
        assertEquals("ffffffffffffffff", PeerId.BROADCAST.toString())
    }

    @Test
    fun comparesByItsBytesAndKeepsItsOwnCopy() {
        val bytes = ByteArray(8) { it.toByte() }
        val peerId = PeerId.of(bytes)
        bytes[0] = 9

        assertEquals(PeerId.of(ByteArray(8) { it.toByte() }), peerId)
        assertEquals(PeerId.of(ByteArray(8) { it.toByte() }).hashCode(), peerId.hashCode())
        assertNotEquals(PeerId.BROADCAST, peerId)
        assertEquals("0001020304050607", peerId.toString())
    }

    @Test
    fun hasExactlyEightBytes() {
        assertFailsWith<IllegalArgumentException> { PeerId.of(ByteArray(7)) }
    }
}
