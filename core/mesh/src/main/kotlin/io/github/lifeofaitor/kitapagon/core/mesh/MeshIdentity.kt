package io.github.lifeofaitor.kitapagon.core.mesh

import java.security.SecureRandom

/**
 * Who this phone is on the mesh during one session: keys created when the mesh is turned on, kept only in memory
 * and never written anywhere, so nobody can follow the phone from one day to the next (decision 0020).
 *
 * BitChat derives the peer identifier from a Noise (X25519) public key. Only the public half is kept: the private
 * half will be needed for private messages, which come later.
 */
class MeshIdentity private constructor(
    val nickname: String,
    private val noisePublicKey: ByteArray,
    private val signingPrivateKey: ByteArray,
) {
    init {
        require(nickname.isNotBlank()) { "A nickname cannot be empty." }
        require(nickname.toByteArray(Charsets.UTF_8).size <= MAX_NICKNAME_BYTES) { "The nickname is too long." }
    }

    private val signingPublicKey = Ed25519.publicKeyOf(signingPrivateKey)

    val peerId: PeerId = PeerId.ofNoisePublicKey(noisePublicKey)

    fun announcement(): IdentityAnnouncement = IdentityAnnouncement(nickname, noisePublicKey, signingPublicKey)

    /** The same packet signed by this phone over the bytes that BitChat checks. */
    fun sign(packet: MeshPacket): MeshPacket =
        packet.withSignature(Ed25519.sign(signingPrivateKey, SigningPreimage.forSigning(packet)))

    // Never the keys.
    override fun toString(): String = "MeshIdentity($peerId)"

    companion object {
        /**
         * Keeps the announcement under 100 bytes, which BitChat never compresses: two apps may compress the same
         * bytes differently, and then iOS would reject the signature (investigación 14).
         */
        const val MAX_NICKNAME_BYTES = 29

        fun create(
            nickname: String,
            random: SecureRandom = SecureRandom(),
        ): MeshIdentity =
            MeshIdentity(nickname, X25519.publicKeyOf(X25519.newPrivateKey(random)), Ed25519.newPrivateKey(random))

        /** A fixed identity for tests, built from known private keys. */
        internal fun fromPrivateKeys(
            nickname: String,
            noisePrivateKey: ByteArray,
            signingPrivateKey: ByteArray,
        ): MeshIdentity = MeshIdentity(nickname, X25519.publicKeyOf(noisePrivateKey), signingPrivateKey.copyOf())
    }
}
