package io.github.lifeofaitor.kitapagon.feature.mesh.radio

/**
 * The frames waiting to be written on one link. Android takes one write or notification at a time on a link and
 * says when it finished, so the next frame waits for that. A full queue refuses new frames, as BitChat does: the
 * mesh tolerates a lost frame because announcements repeat and other phones relay the same packets.
 */
internal class LinkWriteQueue(
    private val capacity: Int = DEFAULT_CAPACITY,
) {
    private val waiting = ArrayDeque<ByteArray>()
    private var isWriting = false

    /** Adds a frame and returns it when it can be written at once; null when it waits or the queue is full. */
    fun add(frame: ByteArray): ByteArray? =
        when {
            !isWriting -> frame.also { isWriting = true }
            waiting.size < capacity -> null.also { waiting.addLast(frame) }
            else -> null
        }

    /** The write in progress finished, well or not; returns the next frame to write, if any. */
    fun finished(): ByteArray? {
        val next = waiting.removeFirstOrNull()
        isWriting = next != null
        return next
    }

    private companion object {
        // About 33 KB per link with 517-byte writes, so 8 links stay well within a modest phone's memory.
        const val DEFAULT_CAPACITY = 64
    }
}
