package io.github.lifeofaitor.kitapagon.core.zim

import com.github.luben.zstd.Zstd
import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BoundedReadTest {
    @Test
    fun readsEverythingUpToTheLimitIncluded() {
        val bytes = ByteArray(100_000) { it.toByte() }

        assertContentEquals(bytes, readAtMost(ByteArrayInputStream(bytes), 100_000))
        assertNull(readAtMost(ByteArrayInputStream(bytes), 99_999))
    }

    @Test
    fun aSmallFrameThatExpandsBeyondTheLimitIsRefused() {
        val bomb = Zstd.compress(ByteArray(50 * 1024 * 1024))

        assertEquals(true, bomb.size < 10_000)
        assertNull(ComputerZstd.decompress(bomb, 1024 * 1024))
    }

    @Test
    fun aBrokenFrameIsRefused() {
        assertNull(ComputerZstd.decompress(ByteArray(64) { 7 }, 1024))
    }
}
