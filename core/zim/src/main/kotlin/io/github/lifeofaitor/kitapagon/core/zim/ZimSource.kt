package io.github.lifeofaitor.kitapagon.core.zim

import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile

/** The bytes of a ZIM file, read in pieces: a whole Wikipedia can be larger than any phone's memory. */
interface ZimSource : Closeable {
    val size: Long

    /** Exactly [length] bytes from [position]; a piece outside the file is a [ZimFormatException]. */
    fun read(
        position: Long,
        length: Int,
    ): ByteArray
}

/** A ZIM file on the phone. Reads are serialised, because the reading screen may ask from several threads. */
class FileZimSource(
    file: File,
) : ZimSource {
    private val access = RandomAccessFile(file, "r")
    override val size: Long = access.length()

    @Synchronized
    override fun read(
        position: Long,
        length: Int,
    ): ByteArray {
        checkRange(position, length, size)
        val bytes = ByteArray(length)
        access.seek(position)
        access.readFully(bytes)
        return bytes
    }

    override fun close() = access.close()
}

/** Refuses a piece that does not lie entirely inside a source of [size] bytes. */
internal fun checkRange(
    position: Long,
    length: Int,
    size: Long,
) {
    if (position < 0 || length < 0 || position > size - length) {
        throw ZimFormatException("The file has no $length bytes at $position.")
    }
}

/** The file breaks the ZIM format or the limits of the reader; the reader refuses it instead of guessing. */
class ZimFormatException(
    message: String,
) : Exception(message)
