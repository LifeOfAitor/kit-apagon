package io.github.lifeofaitor.kitapagon.core.zim

import com.github.luben.zstd.ZstdException
import com.github.luben.zstd.ZstdInputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException

/** The zstd of the computer, through the same bounded read the app uses. */
object ComputerZstd : ZstdDecompressor {
    override fun decompress(
        compressed: ByteArray,
        maxBytes: Int,
    ): ByteArray? =
        try {
            ZstdInputStream(ByteArrayInputStream(compressed)).use { readAtMost(it, maxBytes) }
        } catch (expectedForBrokenFrames: IOException) {
            null
        } catch (expectedForBrokenFrames: ZstdException) {
            null
        }
}

/** A ZIM file kept in memory, to try damaged copies of the test file. */
class BytesZimSource(
    private val bytes: ByteArray,
) : ZimSource {
    override val size: Long = bytes.size.toLong()

    override fun read(
        position: Long,
        length: Int,
    ): ByteArray {
        checkRange(position, length, size)
        return bytes.copyOfRange(position.toInt(), position.toInt() + length)
    }

    override fun close() = Unit
}

/** The file written by `core/zim/fixtures/generate_fixtures.py` with python-libzim. */
object TestArchives {
    val file: File = File(checkNotNull(javaClass.getResource("/prueba.zim")).toURI())

    fun open(limits: ZimLimits = ZimLimits()): ZimArchive = ZimArchive.open(FileZimSource(file), ComputerZstd, limits)
}
