package io.github.lifeofaitor.kitapagon.core.mesh

import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.params.X25519PrivateKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import java.security.SecureRandom

/** Ed25519 signatures (RFC 8032) through the lightweight API of Bouncy Castle: Android 8 lacks them (decision 0021). */
internal object Ed25519 {
    const val KEY_SIZE = 32
    const val SIGNATURE_SIZE = 64

    fun newPrivateKey(random: SecureRandom): ByteArray = Ed25519PrivateKeyParameters(random).encoded

    fun publicKeyOf(privateKey: ByteArray): ByteArray =
        Ed25519PrivateKeyParameters(privateKey, 0).generatePublicKey().encoded

    fun sign(
        privateKey: ByteArray,
        message: ByteArray,
    ): ByteArray =
        Ed25519Signer().run {
            init(true, Ed25519PrivateKeyParameters(privateKey, 0))
            update(message, 0, message.size)
            generateSignature()
        }

    /** False for a wrong signature, and also for a key or signature that is not even well formed. */
    fun verify(
        publicKey: ByteArray,
        message: ByteArray,
        signature: ByteArray,
    ): Boolean {
        if (publicKey.size != KEY_SIZE || signature.size != SIGNATURE_SIZE) return false
        return try {
            Ed25519Signer().run {
                init(false, Ed25519PublicKeyParameters(publicKey, 0))
                update(message, 0, message.size)
                verifySignature(signature)
            }
        } catch (expectedForKeysThatAreNotAPoint: IllegalArgumentException) {
            false
        }
    }
}

/** X25519 keys (RFC 7748) for the identity that BitChat derives the peer identifier from. */
internal object X25519 {
    fun newPrivateKey(random: SecureRandom): ByteArray = X25519PrivateKeyParameters(random).encoded

    fun publicKeyOf(privateKey: ByteArray): ByteArray =
        X25519PrivateKeyParameters(privateKey, 0).generatePublicKey().encoded
}
