package io.github.lifeofaitor.kitapagon.core.zim

import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

/**
 * A ZIM file stored inside a larger file, such as the essential Wikipedia inside the APK, read in place from
 * [offset] through [channel]. Reads give the position themselves, so several threads can read without a lock.
 * Closing it closes [owner], which holds the channel open.
 */
class RegionZimSource(
    private val channel: FileChannel,
    private val offset: Long,
    override val size: Long,
    private val owner: Closeable,
) : ZimSource {
    override fun read(
        position: Long,
        length: Int,
    ): ByteArray {
        checkRange(position, length, size)
        val buffer = ByteBuffer.allocate(length)
        var filePosition = offset + position
        while (buffer.hasRemaining()) {
            val read = channel.read(buffer, filePosition)
            if (read < 0) throw ZimFormatException("The file ends before the $length bytes at $position.")
            filePosition += read
        }
        return buffer.array()
    }

    override fun close() = owner.close()
}
