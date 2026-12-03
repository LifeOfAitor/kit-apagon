package io.github.lifeofaitor.kitapagon.core.zim

import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RegionZimSourceTest {
    @TempDir
    lateinit var temporaryDirectory: File

    private val zim = TestArchives.file.readBytes()
    private val before = ByteArray(BEFORE_SIZE) { 0x41 }
    private val after = ByteArray(AFTER_SIZE) { 0x5A }

    // The test file between other bytes, as the essential Wikipedia lies between the other files of the APK.
    private val container by lazy {
        File(temporaryDirectory, "app.apk").apply { writeBytes(before + zim + after) }
    }

    private fun openRegion(): RegionZimSource {
        val access = RandomAccessFile(container, "r")
        return RegionZimSource(access.channel, before.size.toLong(), zim.size.toLong(), access)
    }

    @Test
    fun readsTheArchiveInsideAnotherFileAsIfItWereAlone() {
        ZimArchive.open(openRegion(), ComputerZstd).use { archive ->
            val main = assertNotNull(archive.mainPage())
            val article = assertNotNull(archive.entry("Primeros_auxilios"))

            assertEquals("Portada", main.path)
            assertEquals(8597, archive.content(article).size)
            assertEquals("Prueba de Kit Apagón", archive.metadata("Title"))
        }
    }

    @Test
    fun givesTheSameBytesAsTheFileAlone() {
        openRegion().use { region ->
            assertEquals(zim.size.toLong(), region.size)
            assertContentEquals(zim.copyOfRange(0, 80), region.read(0, 80))
            assertContentEquals(zim.copyOfRange(zim.size - 32, zim.size), region.read(zim.size - 32L, 32))
        }
    }

    @Test
    fun neverReadsTheBytesAroundTheRegion() {
        openRegion().use { region ->
            assertFailsWith<ZimFormatException> { region.read(-1, 1) }
            assertFailsWith<ZimFormatException> { region.read(zim.size - 1L, 2) }
            assertFailsWith<ZimFormatException> { region.read(0, -1) }
        }
    }

    @Test
    fun aRegionLongerThanTheFileIsADamagedFile() {
        val access = RandomAccessFile(container, "r")
        val beyondTheEnd = RegionZimSource(access.channel, before.size.toLong(), zim.size + AFTER_SIZE + 1L, access)

        beyondTheEnd.use { region ->
            assertFailsWith<ZimFormatException> { region.read(zim.size.toLong(), AFTER_SIZE + 1) }
        }
    }

    @Test
    fun severalThreadsReadTheRightBytesAtOnce() {
        val pool = Executors.newFixedThreadPool(THREADS)
        try {
            openRegion().use { region ->
                val reads =
                    (0 until READS).map { index ->
                        val position = (index * STEP) % (zim.size - PIECE)
                        pool.submit(Callable { position to region.read(position.toLong(), PIECE) })
                    }
                reads.forEach { read ->
                    val (position, bytes) = read.get()
                    assertContentEquals(zim.copyOfRange(position, position + PIECE), bytes)
                }
            }
        } finally {
            pool.shutdown()
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS))
        }
    }

    @Test
    fun closingTheSourceClosesWhatHoldsTheFileOpen() {
        val access = RandomAccessFile(container, "r")

        RegionZimSource(access.channel, before.size.toLong(), zim.size.toLong(), access).close()

        assertTrue(!access.channel.isOpen)
    }

    private companion object {
        const val BEFORE_SIZE = 1_234
        const val AFTER_SIZE = 567
        const val THREADS = 8
        const val READS = 200
        const val STEP = 997
        const val PIECE = 64
    }
}
