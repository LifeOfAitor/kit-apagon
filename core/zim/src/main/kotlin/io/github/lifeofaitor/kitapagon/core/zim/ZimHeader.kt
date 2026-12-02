package io.github.lifeofaitor.kitapagon.core.zim

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The fixed start of a ZIM file (https://wiki.openzim.org/wiki/ZIM_file_format): how many entries and clusters it
 * has and where their lists are. All numbers are little-endian.
 */
internal class ZimHeader private constructor(
    /** The entries, ordered by namespace and path. */
    val entries: PointerList,
    val clusters: PointerList,
    val mimeListPosition: Long,
    /** The entry of the main page, or null when the header has none. */
    val mainPageIndex: Int?,
    /** Where the 16-byte checksum starts, which is also where the last cluster ends. */
    val checksumPosition: Long,
) {
    companion object {
        const val SIZE = 80
        private const val MAGIC = 0x044D495A
        private const val SUPPORTED_MAJOR_VERSION = 6

        // Version 6.1 moved articles to the "C" namespace, which is what Kiwix publishes today.
        private const val FIRST_SUPPORTED_MINOR_VERSION = 1
        private const val NO_MAIN_PAGE = -1
        private const val UUID_SIZE = 16

        fun read(source: ZimSource): ZimHeader {
            val buffer = ByteBuffer.wrap(source.read(0, SIZE)).order(ByteOrder.LITTLE_ENDIAN)
            val magic = buffer.getInt()
            val major = buffer.getShort().toInt()
            val minor = buffer.getShort().toInt()
            if (magic != MAGIC || major != SUPPORTED_MAJOR_VERSION || minor < FIRST_SUPPORTED_MINOR_VERSION) {
                throw ZimFormatException("Not a ZIM file this reader supports (version $major.$minor).")
            }
            buffer.position(buffer.position() + UUID_SIZE)
            val header = fromFields(buffer)
            header.checkAgainst(source.size)
            return header
        }

        private fun fromFields(buffer: ByteBuffer): ZimHeader {
            val entryCount = buffer.getInt()
            val clusterCount = buffer.getInt()
            val pathPointerPosition = buffer.getLong()
            buffer.getLong() // The old title index, which newer files no longer fill.
            val clusterPointerPosition = buffer.getLong()
            val mimeListPosition = buffer.getLong()
            val mainPage = buffer.getInt()
            buffer.getInt() // The layout page, unused since version 6.
            val checksumPosition = buffer.getLong()
            return ZimHeader(
                PointerList(pathPointerPosition, entryCount),
                PointerList(clusterPointerPosition, clusterCount),
                mimeListPosition,
                mainPage.takeIf { it != NO_MAIN_PAGE },
                checksumPosition,
            )
        }
    }

    // A header that points outside the file would make every later read fail in a less clear way.
    private fun checkAgainst(fileSize: Long) {
        val fits = entries.fitsIn(fileSize) && clusters.fitsIn(fileSize)
        if (!fits || mimeListPosition !in SIZE until fileSize || checksumPosition !in SIZE..fileSize) {
            throw ZimFormatException("The header points outside the file.")
        }
    }
}

/** A list of [count] 8-byte positions that starts at [position]: the entries or the clusters of the file. */
internal class PointerList(
    val position: Long,
    val count: Int,
) {
    fun positionOf(index: Int): Long = position + index.toLong() * Long.SIZE_BYTES

    fun fitsIn(fileSize: Long): Boolean =
        count >= 0 && position >= ZimHeader.SIZE && position <= fileSize - count.toLong() * Long.SIZE_BYTES
}
