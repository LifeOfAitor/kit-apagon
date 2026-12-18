package io.github.lifeofaitor.kitapagon.core.packageformat

import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Reads and validates the header of a PMTiles file without loading the rest of it. The header also says where the file
 * ends, so a map that lost its end is known to be damaged instead of being drawn blank.
 */
object PmtilesHeaderReader {
    fun read(file: File): PmtilesHeaderResult {
        val headerBytes =
            readHeaderBytes(file)
                ?: return PmtilesHeaderResult.Invalid(InvalidPmtilesHeaderReason.UNREADABLE_FILE)
        val result = PmtilesHeaderParser.parse(headerBytes)
        val isCutShort =
            result is PmtilesHeaderResult.Valid && file.length() < PmtilesHeaderParser.fileLengthOf(headerBytes)
        return if (isCutShort) PmtilesHeaderResult.Invalid(InvalidPmtilesHeaderReason.INCOMPLETE_FILE) else result
    }

    private fun readHeaderBytes(file: File): ByteArray? =
        try {
            file.inputStream().use { input -> input.readUpTo(PmtilesHeaderParser.HEADER_LENGTH) }
        } catch (expectedWhenTheFileCannotBeOpened: IOException) {
            null
        }

    // InputStream.readNBytes needs Android 13, and this module also runs on Android 8 (decision 0002).
    private fun InputStream.readUpTo(maximumLength: Int): ByteArray {
        val buffer = ByteArray(maximumLength)
        var totalRead = 0
        var lastRead = 0
        while (totalRead < maximumLength && lastRead != END_OF_STREAM) {
            lastRead = read(buffer, totalRead, maximumLength - totalRead)
            if (lastRead != END_OF_STREAM) totalRead += lastRead
        }
        return buffer.copyOf(totalRead)
    }

    private const val END_OF_STREAM = -1
}
