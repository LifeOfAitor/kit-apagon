package io.github.lifeofaitor.kitapagon.core.mesh

import java.nio.ByteBuffer

/**
 * One piece of a packet too big for a single Bluetooth write: an 8-byte identifier shared by all the pieces,
 * the index of this piece and the total, both 16-bit, the type of the original packet and a slice of its frame
 * (`FragmentPayload.kt`, WHITEPAPER.md section 4.4).
 */
class Fragment private constructor(
    private val identifier: ByteArray,
    val index: Int,
    val total: Int,
    val originalType: Int,
    private val data: ByteArray,
) {
    /** The identifier as text, to tell the pieces of one packet from those of another. */
    val identifierText: String get() = identifier.toHexString()

    val size: Int get() = data.size

    fun dataCopy(): ByteArray = data.copyOf()

    companion object {
        private const val IDENTIFIER_SIZE = 8
        private const val HEADER_SIZE = IDENTIFIER_SIZE + Short.SIZE_BYTES + Short.SIZE_BYTES + Byte.SIZE_BYTES

        /** The fragment in the payload of a fragment packet, or null if it is malformed or empty. */
        fun decode(payload: ByteArray): Fragment? {
            if (payload.size <= HEADER_SIZE) return null
            val buffer = ByteBuffer.wrap(payload)
            val identifier = ByteArray(IDENTIFIER_SIZE).also { buffer.get(it) }
            val index = buffer.getShort().toUShort().toInt()
            val total = buffer.getShort().toUShort().toInt()
            val originalType = buffer.get().toUByte().toInt()
            val data = ByteArray(buffer.remaining()).also { buffer.get(it) }
            return Fragment(identifier, index, total, originalType, data).takeIf { total > 0 && index < total }
        }
    }
}
