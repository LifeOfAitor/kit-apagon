package io.github.lifeofaitor.kitapagon.core.mesh

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * The payload of an announcement: who a phone says it is (`AnnouncementPacket` in `Packets.swift`). It is a list
 * of type, length and value entries; this app writes only the three that BitChat requires and never the list of
 * neighbours, which would show who is near whom (decision 0020).
 */
class IdentityAnnouncement(
    val nickname: String,
    /** Curve25519 public key for Noise, 32 bytes; the peer identifier comes from it. */
    val noisePublicKey: ByteArray,
    /** Ed25519 public key that verifies the packets this phone signs, 32 bytes. */
    val signingPublicKey: ByteArray,
) {
    init {
        require(nickname.toByteArray(Charsets.UTF_8).size <= MAX_VALUE_LENGTH) { "The nickname is too long." }
        require(noisePublicKey.size == KEY_SIZE && signingPublicKey.size == KEY_SIZE) { "Keys have 32 bytes." }
    }

    fun encode(): ByteArray =
        ByteArrayOutputStream()
            .apply {
                writeEntry(NICKNAME, nickname.toByteArray(Charsets.UTF_8))
                writeEntry(NOISE_PUBLIC_KEY, noisePublicKey)
                writeEntry(SIGNING_PUBLIC_KEY, signingPublicKey)
            }.toByteArray()

    private fun ByteArrayOutputStream.writeEntry(
        type: Int,
        value: ByteArray,
    ) {
        write(type)
        write(value.size)
        write(value)
    }

    companion object {
        private const val NICKNAME = 0x01
        private const val NOISE_PUBLIC_KEY = 0x02
        private const val SIGNING_PUBLIC_KEY = 0x03
        private const val MAX_VALUE_LENGTH = 255
        private const val KEY_SIZE = 32

        /**
         * The announcement in a payload, or null if it is malformed or lacks one of the three required entries.
         * Unknown entries, such as capabilities or neighbours, are skipped; a single byte left at the end is
         * allowed, as in the iOS app.
         */
        fun decode(payload: ByteArray): IdentityAnnouncement? =
            try {
                fromEntries(entriesOf(payload))
            } catch (expectedForMalformedAnnouncements: MalformedPacketException) {
                null
            }

        private fun entriesOf(payload: ByteArray): Map<Int, ByteArray> {
            val buffer = ByteBuffer.wrap(payload)
            val entries = mutableMapOf<Int, ByteArray>()
            while (buffer.remaining() >= 2) {
                val type = buffer.get().toUByte().toInt()
                val length = buffer.get().toUByte().toInt()
                malformedUnless(buffer.remaining() >= length) { "An entry is longer than the announcement." }
                entries[type] = ByteArray(length).also { buffer.get(it) }
            }
            return entries
        }

        private fun fromEntries(entries: Map<Int, ByteArray>): IdentityAnnouncement? {
            val nickname = entries[NICKNAME]?.let(::strictUtf8)
            val noisePublicKey = entries[NOISE_PUBLIC_KEY]?.takeIf { it.size == KEY_SIZE }
            val signingPublicKey = entries[SIGNING_PUBLIC_KEY]?.takeIf { it.size == KEY_SIZE }
            return if (nickname != null && noisePublicKey != null && signingPublicKey != null) {
                IdentityAnnouncement(nickname, noisePublicKey, signingPublicKey)
            } else {
                null
            }
        }

        // Swift rejects invalid UTF-8 instead of replacing it, so a nickname must be valid to be accepted.
        private fun strictUtf8(bytes: ByteArray): String? =
            try {
                Charsets.UTF_8
                    .newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString()
            } catch (expectedForInvalidText: CharacterCodingException) {
                null
            }
    }
}
