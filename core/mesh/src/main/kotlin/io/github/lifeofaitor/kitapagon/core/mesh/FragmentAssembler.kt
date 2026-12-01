package io.github.lifeofaitor.kitapagon.core.mesh

import java.io.ByteArrayOutputStream

/**
 * Joins the fragments of the packets this app reads back into their frames. It keeps bounded memory whatever
 * nearby phones send: few packets at a time, a size limit for each and for all together, and 30 seconds to
 * complete one, as in BitChat (WHITEPAPER.md section 4.4). Fragments of other packets are only relayed.
 */
class FragmentAssembler(
    private val readTypes: Set<Int>,
    private val clockMillis: () -> Long,
    private val limits: Limits = Limits(),
) {
    /** How much a modest phone may hold of incomplete packets. */
    class Limits(
        val maxPacketsAtOnce: Int = DEFAULT_MAX_PACKETS_AT_ONCE,
        val maxBytesPerPacket: Int = DEFAULT_MAX_BYTES_PER_PACKET,
        val maxBytesInTotal: Int = DEFAULT_MAX_BYTES_IN_TOTAL,
        val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    ) {
        private companion object {
            const val DEFAULT_MAX_PACKETS_AT_ONCE = 32

            // The largest payload that is read, 128 KiB, plus the largest header, route and signature.
            const val DEFAULT_MAX_BYTES_PER_PACKET = 132 * 1024
            const val DEFAULT_MAX_BYTES_IN_TOTAL = 1024 * 1024
            const val DEFAULT_TIMEOUT_MILLIS = 30_000L
        }
    }

    private val pending = LinkedHashMap<String, PendingPacket>()

    /** The whole frame once the last missing fragment arrives, or null while pieces are missing or if refused. */
    fun add(
        sender: PeerId,
        fragment: Fragment,
    ): ByteArray? {
        if (fragment.originalType !in readTypes) return null
        val now = clockMillis()
        pending.values.removeAll { now - it.startedMillis > limits.timeoutMillis }
        val frame = store("$sender/${fragment.identifierText}", fragment, now)
        if (frame == null) evictOldestWhileOverLimits()
        return frame
    }

    private fun store(
        key: String,
        fragment: Fragment,
        now: Long,
    ): ByteArray? {
        val packet = pending.getOrPut(key) { PendingPacket(fragment.total, fragment.originalType, now) }
        val fits = packet.accepts(fragment) && packet.bytes + fragment.size <= limits.maxBytesPerPacket
        if (fits) packet.pieces.putIfAbsent(fragment.index, fragment.dataCopy())
        val frame = if (fits) packet.frameIfComplete() else null
        if (!fits || frame != null) pending.remove(key)
        return frame
    }

    private fun evictOldestWhileOverLimits() {
        while (pending.size > limits.maxPacketsAtOnce || pending.values.sumOf { it.bytes } > limits.maxBytesInTotal) {
            pending.remove(pending.keys.first())
        }
    }

    private class PendingPacket(
        val total: Int,
        val originalType: Int,
        val startedMillis: Long,
    ) {
        val pieces = sortedMapOf<Int, ByteArray>()
        val bytes: Int get() = pieces.values.sumOf { it.size }

        // A piece that disagrees with the first about the total or the type means the packet cannot be trusted.
        fun accepts(fragment: Fragment): Boolean = fragment.total == total && fragment.originalType == originalType

        fun frameIfComplete(): ByteArray? =
            if (pieces.size == total) {
                ByteArrayOutputStream(bytes).apply { pieces.values.forEach { write(it) } }.toByteArray()
            } else {
                null
            }
    }
}
