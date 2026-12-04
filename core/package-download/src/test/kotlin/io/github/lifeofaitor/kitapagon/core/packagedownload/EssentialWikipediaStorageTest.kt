package io.github.lifeofaitor.kitapagon.core.packagedownload

import io.github.lifeofaitor.kitapagon.core.packageformat.essentialWikipedia
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class EssentialWikipediaStorageTest {
    @TempDir
    lateinit var temporaryDirectory: File

    private val server = MockWebServer().apply { start() }
    private val zim = Random(3).nextBytes(120_000)
    private val essential = essentialWikipedia(generatedOn = "2027-01-02", sizeBytes = 120_000, sha256 = sha256Of(zim))
    private val target by lazy {
        DownloadableEssential(essential, listOf(server.url("/2027-01-02/wikipedia-esencial-2027-01-02.zim").toString()))
    }
    private val storage by lazy { EssentialWikipediaStorage(File(temporaryDirectory, "wikipedia-esencial")) }
    private val installer by lazy { EssentialWikipediaInstaller(storage, VerifiedDownloader(HttpDownloads())) }

    @AfterEach
    fun stopServer() = server.close()

    @Test
    fun downloadsTheEssentialWikipediaAndKeepsItOnceChecked() {
        server.dispatcher = BundleDispatcher(zim)
        val observer = RecordingObserver()

        val installed = assertIs<EssentialWikipediaInstall.Installed>(installer.install(target, observer))

        assertEquals(File(storage.directory, "wikipedia-esencial-2027-01-02.zim"), installed.file)
        assertContentEquals(zim, installed.file.readBytes())
        assertEquals(listOf(installed.file), storage.downloaded())
        assertFalse(storage.partFileOf(essential).exists())
        assertEquals(DownloadProgress(120_000, 120_000), observer.progress.last())
    }

    @Test
    fun replacesTheEssentialWikipediaDownloadedBefore() {
        server.dispatcher = BundleDispatcher(zim)
        val previous = File(storage.directory.apply { mkdirs() }, "wikipedia-esencial-2026-12-03.zim")
        previous.writeText("previous")

        val installed = assertIs<EssentialWikipediaInstall.Installed>(installer.install(target, RecordingObserver()))

        assertEquals(listOf(installed.file), storage.downloaded())
        assertFalse(previous.exists())
    }

    @Test
    fun resumesFromWhatAlreadyArrived() {
        server.dispatcher = BundleDispatcher(zim)
        storage.directory.mkdirs()
        storage.partFileOf(essential).writeBytes(zim.copyOf(100_000))

        assertIs<EssentialWikipediaInstall.Installed>(installer.install(target, RecordingObserver()))

        assertEquals("bytes=100000-119999", server.takeRequest().headers["Range"])
    }

    @Test
    fun discardsWhatArrivedOfAnotherEssentialWikipedia() {
        server.dispatcher = BundleDispatcher(zim)
        val olderPart = File(storage.directory.apply { mkdirs() }, "wikipedia-esencial-2026-12-03.zim.part")
        olderPart.writeText("part of an older one")

        assertIs<EssentialWikipediaInstall.Installed>(installer.install(target, RecordingObserver()))

        assertFalse(olderPart.exists())
    }

    @Test
    fun aStoppedDownloadKeepsWhatArrivedAndIsNotListed() {
        server.dispatcher = BundleDispatcher(zim)

        val result = installer.install(target, RecordingObserver(stopAfterBytes = 1))

        assertEquals(EssentialWikipediaInstall.Stopped, result)
        assertTrue(storage.partFileOf(essential).length() > 0)
        assertEquals(emptyList(), storage.downloaded())
    }

    @Test
    fun doesNotStartWithoutRoomToKeepIt() {
        val withoutRoom = EssentialWikipediaInstaller(storage, VerifiedDownloader(HttpDownloads())) { 1_000_000 }

        val result = withoutRoom.install(target, RecordingObserver())

        assertEquals(EssentialWikipediaInstall.NotEnoughSpace(120_000 + PackageInstaller.SPACE_MARGIN_BYTES), result)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun aDamagedFileIsNeverKept() {
        server.dispatcher = BundleDispatcher(Random(4).nextBytes(120_000))

        val result = installer.install(target, RecordingObserver())

        assertEquals(EssentialWikipediaInstall.Failed(DownloadFailure.DAMAGED), result)
        assertEquals(emptyList(), storage.downloaded())
        assertFalse(storage.partFileOf(essential).exists())
    }

    @Test
    fun withoutAnyDownloadThereIsNothingToList() {
        assertEquals(emptyList(), storage.downloaded())
    }
}
