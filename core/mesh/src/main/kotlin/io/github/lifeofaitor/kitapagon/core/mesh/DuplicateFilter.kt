package io.github.lifeofaitor.kitapagon.core.mesh

import java.security.MessageDigest

/**
 * Remembers the packets already seen, so each one is read and relayed once: the last 1000 for 5 minutes, as in
 * BitChat (WHITEPAPER.md section 4.2). A packet is known by its sender, timestamp, type and the start of a
 * digest of its payload, like `BLEIngressLinkRegistry.messageID` in the iOS app, so two packets sent in the same
 * millisecond are still told apart.
 */
class DuplicateFilter(
    private val clockMillis: () -> Long,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    private val maxAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS,
) {
    private val seenAt = LinkedHashMap<String, Long>()

    /** True the first time a packet is seen, false for every copy that follows while it is remembered. */
    fun firstTime(packet: MeshPacket): Boolean {
        val now = clockMillis()
        seenAt.values.removeAll { now - it > maxAgeMillis }
        val key = keyOf(packet)
        if (key in seenAt) return false
        seenAt[key] = now
        if (seenAt.size > maxEntries) seenAt.remove(seenAt.keys.first())
        return true
    }

    companion object {
        private const val DEFAULT_MAX_ENTRIES = 1000
        private const val DEFAULT_MAX_AGE_MILLIS = 5 * 60 * 1000L
        private const val DIGEST_PREFIX_BYTES = 4

        /** The same text for every copy of a packet, whichever relay it came through. */
        internal fun keyOf(packet: MeshPacket): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(packet.body.wireBytes)
            val digestPrefix = digest.copyOf(DIGEST_PREFIX_BYTES).toHexString()
            return "${packet.sender}-${packet.header.timestampMillis}-${packet.header.type}-$digestPrefix"
        }
    }
}
