package io.github.lifeofaitor.kitapagon.core.mesh

import java.security.MessageDigest

/**
 * The identifier of a phone on the mesh: 8 bytes, written as 16 hexadecimal digits. BitChat derives it from
 * the SHA-256 of the Noise public key, so it changes whenever the identity does (decision 0020).
 */
class PeerId private constructor(
    private val bytes: ByteArray,
) {
    fun toByteArray(): ByteArray = bytes.copyOf()

    override fun equals(other: Any?): Boolean = other is PeerId && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = bytes.contentHashCode()

    override fun toString(): String = bytes.toHexString()

    companion object {
        const val SIZE_IN_BYTES = 8

        /** The recipient of a packet meant for every phone, as BitChat writes it: all bits set. */
        val BROADCAST = PeerId(ByteArray(SIZE_IN_BYTES) { -1 })

        fun of(bytes: ByteArray): PeerId {
            require(bytes.size == SIZE_IN_BYTES) { "A peer identifier has $SIZE_IN_BYTES bytes, not ${bytes.size}." }
            return PeerId(bytes.copyOf())
        }

        fun ofNoisePublicKey(noisePublicKey: ByteArray): PeerId =
            PeerId(MessageDigest.getInstance("SHA-256").digest(noisePublicKey).copyOf(SIZE_IN_BYTES))
    }
}
