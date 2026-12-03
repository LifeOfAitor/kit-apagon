package io.github.lifeofaitor.kitapagon.feature.wikipedia

import com.github.luben.zstd.ZstdException
import com.github.luben.zstd.ZstdInputStreamNoFinalizer
import io.github.lifeofaitor.kitapagon.core.zim.ZstdDecompressor
import io.github.lifeofaitor.kitapagon.core.zim.readAtMost
import java.io.ByteArrayInputStream
import java.io.IOException

/**
 * The zstd of the phone, read with the bound of the reader so that a damaged block cannot fill the memory.
 *
 * It uses ZstdInputStreamNoFinalizer, not ZstdInputStream: Android 16 carries, from its copy of commons-compress, a
 * ZstdInputStream of its own whose constructor only throws, and that class can take the place of the one of the
 * library. Nothing else of zstd-jni has such a copy.
 */
object ZstdJniDecompressor : ZstdDecompressor {
    override fun decompress(
        compressed: ByteArray,
        maxBytes: Int,
    ): ByteArray? =
        try {
            ZstdInputStreamNoFinalizer(ByteArrayInputStream(compressed)).use { readAtMost(it, maxBytes) }
        } catch (expectedForBrokenFrames: IOException) {
            null
        } catch (expectedForBrokenFrames: ZstdException) {
            null
        }
}
