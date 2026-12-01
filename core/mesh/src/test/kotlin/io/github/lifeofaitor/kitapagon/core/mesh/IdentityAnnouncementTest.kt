package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class IdentityAnnouncementTest {
    private val noiseKey = ByteArray(32) { 0x11 }
    private val signingKey = ByteArray(32) { 0x22 }

    @Test
    fun writesTheThreeRequiredEntriesAndNothingElse() {
        val encoded = IdentityAnnouncement("Ana", noiseKey, signingKey).encode()

        val expected =
            Frames.concat(
                byteArrayOf(0x01, 3),
                "Ana".toByteArray(),
                byteArrayOf(0x02, 32),
                noiseKey,
                byteArrayOf(0x03, 32),
                signingKey,
            )
        assertContentEquals(expected, encoded)
    }

    @Test
    fun readsAnAnnouncementWithEntriesItDoesNotUseAndATrailingByte() {
        val neighbours = byteArrayOf(0x04, 8) + ByteArray(8) { 0x33 }
        val capabilities = byteArrayOf(0x05, 2, 0x01, 0x02)
        val payload = neighbours + IdentityAnnouncement("Íñigo", noiseKey, signingKey).encode() + capabilities + 0x07

        val announcement = assertNotNull(IdentityAnnouncement.decode(payload))

        assertEquals("Íñigo", announcement.nickname)
        assertContentEquals(noiseKey, announcement.noisePublicKey)
        assertContentEquals(signingKey, announcement.signingPublicKey)
    }

    @Test
    fun rejectsAnAnnouncementWithoutEveryRequiredEntryOrWithShortKeys() {
        val complete = IdentityAnnouncement("Ana", noiseKey, signingKey).encode()
        val withoutSigningKey = complete.copyOf(complete.size - 34)
        val shortKey = byteArrayOf(0x01, 1, 0x41, 0x02, 2, 1, 2, 0x03, 32) + signingKey

        assertNull(IdentityAnnouncement.decode(withoutSigningKey))
        assertNull(IdentityAnnouncement.decode(shortKey))
    }

    @Test
    fun rejectsAnEntryLongerThanTheAnnouncementAndANicknameThatIsNotUtf8() {
        val truncated = IdentityAnnouncement("Ana", noiseKey, signingKey).encode().let { it.copyOf(it.size - 1) }
        val invalidNickname =
            byteArrayOf(0x01, 1, 0xFF.toByte(), 0x02, 32) + noiseKey + byteArrayOf(0x03, 32) + signingKey

        assertNull(IdentityAnnouncement.decode(truncated))
        assertNull(IdentityAnnouncement.decode(invalidNickname))
    }

    @Test
    fun refusesToWriteANicknameOver255BytesOrKeysOfTheWrongSize() {
        assertFailsWith<IllegalArgumentException> { IdentityAnnouncement("ñ".repeat(128), noiseKey, signingKey) }
        assertFailsWith<IllegalArgumentException> { IdentityAnnouncement("Ana", ByteArray(31), signingKey) }
    }
}
