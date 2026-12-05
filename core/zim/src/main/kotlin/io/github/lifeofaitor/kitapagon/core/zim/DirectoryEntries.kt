package io.github.lifeofaitor.kitapagon.core.zim

import java.nio.BufferUnderflowException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Reads the directory entries of a ZIM file: one by its index, or one by its path with a binary search over the
 * list of entries, which is ordered by namespace and path as UTF-8 bytes. Each entry is read from the file when
 * it is needed, so a whole Wikipedia takes no memory until it is read.
 */
internal class DirectoryEntries(
    private val source: ZimSource,
    private val header: ZimHeader,
    private val mimeTypes: List<String>,
) {
    fun entry(index: Int): ZimEntry {
        if (index !in 0 until header.entries.count) throw ZimFormatException("There is no entry $index.")
        val pointer = source.read(header.entries.positionOf(index), Long.SIZE_BYTES)
        return parse(index, ByteBuffer.wrap(pointer).order(ByteOrder.LITTLE_ENDIAN).getLong())
    }

    /** The entry with exactly this namespace and path, or null if the file has none. */
    fun find(
        namespace: Char,
        path: String,
    ): ZimEntry? {
        val wanted = key(namespace, path)
        var low = 0
        var high = header.entries.count - 1
        while (low <= high) {
            val middle = (low + high) ushr 1
            val entry = entry(middle)
            val order = compareBytes(key(entry.namespace, entry.path), wanted)
            when {
                order < 0 -> low = middle + 1
                order > 0 -> high = middle - 1
                else -> return entry
            }
        }
        return null
    }

    // An entry cut short by the end of the file is malformed, not a crash.
    private fun parse(
        index: Int,
        position: Long,
    ): ZimEntry =
        try {
            parseAt(index, position)
        } catch (expectedForCutEntries: BufferUnderflowException) {
            throw ZimFormatException("The entry $index is cut short.")
        }

    private fun parseAt(
        index: Int,
        position: Long,
    ): ZimEntry {
        val bytes = source.read(position, minOf(READ_AHEAD_BYTES.toLong(), source.size - position).toInt())
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val mimeIndex = buffer.getShort().toInt() and UNSIGNED_SHORT
        buffer.get() // The length of an extra parameter that nobody uses.
        val namespace = (buffer.get().toInt() and UNSIGNED_BYTE).toChar()
        buffer.getInt() // The revision, always 0.
        return if (mimeIndex == REDIRECT) {
            val target = buffer.getInt()
            val (path, title) = names(buffer)
            ZimEntry.Redirect(index, namespace, path, title, target)
        } else {
            val mimeType = mimeTypes.getOrNull(mimeIndex) ?: throw ZimFormatException("Unknown MIME type $mimeIndex.")
            val cluster = buffer.getInt()
            val blob = buffer.getInt()
            val (path, title) = names(buffer)
            ZimEntry.Content(index, namespace, path, title, mimeType, ZimEntry.BlobAddress(cluster, blob))
        }
    }

    // A path and a title end with a zero byte; an empty title means the path is the title.
    private fun names(buffer: ByteBuffer): Pair<String, String> {
        val path = zeroTerminated(buffer)
        val title = zeroTerminated(buffer)
        return path to title.ifEmpty { path }
    }

    private fun zeroTerminated(buffer: ByteBuffer): String {
        val start = buffer.position()
        var end = -1
        while (end < 0 && buffer.hasRemaining()) {
            if (buffer.get() == ZERO) end = buffer.position() - 1
        }
        if (end < 0) throw ZimFormatException("An entry name is too long.")
        return String(buffer.array(), start, end - start, Charsets.UTF_8)
    }

    private fun key(
        namespace: Char,
        path: String,
    ): ByteArray = byteArrayOf(namespace.code.toByte()) + path.toByteArray(Charsets.UTF_8)

    private companion object {
        const val REDIRECT = 0xFFFF
        const val UNSIGNED_SHORT = 0xFFFF
        const val UNSIGNED_BYTE = 0xFF
        const val ZERO: Byte = 0

        // An entry is a few dozen bytes plus its path and title; Wikipedia titles are at most 255 bytes.
        const val READ_AHEAD_BYTES = 2048
    }
}

/** Orders byte arrays as unsigned bytes, the order of UTF-8 text by code point that libzim uses. */
internal fun compareBytes(
    first: ByteArray,
    second: ByteArray,
): Int {
    val common = minOf(first.size, second.size)
    for (position in 0 until common) {
        val difference = (first[position].toInt() and BYTE_MASK) - (second[position].toInt() and BYTE_MASK)
        if (difference != 0) return difference
    }
    return first.size - second.size
}

private const val BYTE_MASK = 0xFF
