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

/** The file written by `core/zim/fixtures/generate_fixtures.py` with python-libzim. */
object TestArchives {
    val bytes: ByteArray =
        checkNotNull(
            javaClass.getResourceAsStream("/prueba.zim"),
        ) { "The test file is missing." }.use { it.readBytes() }

    // Other modules receive the file inside a jar, so it is written out once to be read in place.
    val file: File by lazy {
        File.createTempFile("prueba", ".zim").apply {
            deleteOnExit()
            writeBytes(bytes)
        }
    }

    fun open(limits: ZimLimits = ZimLimits()): ZimArchive = ZimArchive.open(FileZimSource(file), ComputerZstd, limits)
}
