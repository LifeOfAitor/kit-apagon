package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The official test vectors of the standards: if the library ever gives other results, the build fails. */
class KeysTest {
    @Test
    fun ed25519MatchesTheFirstTwoTestVectorsOfRfc8032() {
        rfc8032Vectors.forEach { vector ->
            assertContentEquals(vector.publicKey, Ed25519.publicKeyOf(vector.secretKey))
            assertContentEquals(vector.signature, Ed25519.sign(vector.secretKey, vector.message))
            assertTrue(Ed25519.verify(vector.publicKey, vector.message, vector.signature))
        }
    }

    @Test
    fun ed25519RejectsAnyChangeToTheMessageOrTheSignatureAndMalformedInput() {
        val vector = rfc8032Vectors.last()
        val otherSignature = vector.signature.copyOf().also { it[0] = (it[0] + 1).toByte() }

        assertFalse(Ed25519.verify(vector.publicKey, byteArrayOf(0x73), vector.signature))
        assertFalse(Ed25519.verify(vector.publicKey, vector.message, otherSignature))
        assertFalse(Ed25519.verify(vector.publicKey.copyOf(31), vector.message, vector.signature))
        assertFalse(Ed25519.verify(vector.publicKey, vector.message, vector.signature.copyOf(63)))
    }

    @Test
    fun x25519MatchesThePublicKeysOfRfc7748() {
        assertContentEquals(
            hex("8520f0098930a754748b7ddcb43ef75a0dbf3a0d26381af4eba4a98eaa9b4e6a"),
            X25519.publicKeyOf(hex("77076d0a7318a57d3c16c17251b26645df4c2f87ebc0992ab177fba51db92c2a")),
        )
        assertContentEquals(
            hex("de9edb7d7b7dc1b4d35b61c2ece435373f8343c85b78674dadfc7e146f882b4f"),
            X25519.publicKeyOf(hex("5dab087e624a8a4b79e17f8b83800ee66f3bb1292618b6fd1c2f8b27ff88e0eb")),
        )
    }

    private class Vector(
        val secretKey: ByteArray,
        val publicKey: ByteArray,
        val message: ByteArray,
        val signature: ByteArray,
    )

    private val rfc8032Vectors =
        listOf(
            Vector(
                hex("9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60"),
                hex("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a"),
                ByteArray(0),
                hex(
                    "e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e065224901555fb8821590a33bacc61e39701cf9b46b" +
                        "d25bf5f0595bbe24655141438e7a100b",
                ),
            ),
            Vector(
                hex("4ccd089b28ff96da9db6c346ec114e0f5b8a319f35aba624da8cf6ed4fb8a6fb"),
                hex("3d4017c3e843895a92b70aa74d1b7ebc9c982ccf2ec4968cc0cd55f12af4660c"),
                hex("72"),
                hex(
                    "92a009a9f0d4cab8720e820b5f642540a2b27b5416503f8fb3762223ebdb69da085ac1e43e15996e458f3613d0f11d8c" +
                        "387b2eaeb4302aeeb00d291612bb0c00",
                ),
            ),
        )
}

fun hex(text: String): ByteArray = text.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
