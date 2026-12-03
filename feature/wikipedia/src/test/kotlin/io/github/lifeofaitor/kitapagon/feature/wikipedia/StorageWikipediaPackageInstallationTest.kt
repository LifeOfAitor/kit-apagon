package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadFailure
import io.github.lifeofaitor.kitapagon.core.packagedownload.HttpDownloads
import io.github.lifeofaitor.kitapagon.core.packagedownload.PackageVolume
import io.github.lifeofaitor.kitapagon.core.packagedownload.VerifiedDownloader
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaInstall
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageInstaller
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageStorage
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixFlavour
import io.github.lifeofaitor.kitapagon.core.packageformat.RemoteFile
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.security.MessageDigest
import kotlin.random.Random

class StorageWikipediaPackageInstallationTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val zim = Random(3).nextBytes(20_000)
    private val server = MockWebServer().apply { dispatcher = RangeDispatcher(zim) }
    private val phone by lazy { PackageVolume("telefono", temporaryFolder.newFolder("wikipedia"), isRemovable = false) }
    private val storage by lazy { WikipediaPackageStorage(listOf(phone)) }
    private val installation by lazy {
        StorageWikipediaPackageInstallation(
            { storage },
        ) { WikipediaPackageInstaller(it, VerifiedDownloader(HttpDownloads())) }
    }
    private val medicine by lazy {
        server.start()
        KiwixCollection(
            "medicine",
            "Medicina",
            KiwixFlavour.NOPIC,
            "2026-10",
            RemoteFile(
                server.url("/wikipedia_es_medicine_nopic_2026-10.zim").toString(),
                zim.size.toLong(),
                MessageDigest.getInstance("SHA-256").digest(zim).toHexString(),
            ),
        )
    }

    @After
    fun stopServer() = server.close()

    @Test
    fun countsTheProgressFromWhatACutDownloadHadReceived() {
        storage.partFileOf(medicine, phone).writeBytes(zim.copyOf(15_000))
        val observer = RecordingObserver()

        val result = installation.install(medicine, "telefono", observer)

        assertTrue(result is WikipediaInstall.Installed)
        assertTrue(observer.reports.first().first > 15_000)
        assertEquals(zim.size.toLong() to zim.size.toLong(), observer.reports.last())
    }

    @Test
    fun aPlaceThatIsGoneIsAStorageFailure() {
        assertEquals(
            WikipediaInstall.Failed(DownloadFailure.STORAGE),
            installation.install(medicine, "tarjeta", RecordingObserver()),
        )
    }

    private class RecordingObserver : DownloadObserver {
        val reports = mutableListOf<Pair<Long, Long>>()

        override fun shouldStop() = false

        override fun onProgress(
            receivedBytes: Long,
            totalBytes: Long,
        ) {
            reports += receivedBytes to totalBytes
        }
    }

    // Answers each range request with exactly those bytes, as Kiwix and its mirrors do.
    private class RangeDispatcher(
        private val bytes: ByteArray,
    ) : Dispatcher() {
        override fun dispatch(request: RecordedRequest): MockResponse {
            val (first, last) =
                Regex(
                    "^bytes=([0-9]+)-([0-9]+)$",
                ).matchEntire(request.headers["Range"].orEmpty())!!.destructured
            val piece = bytes.copyOfRange(first.toInt(), last.toInt() + 1)
            return MockResponse
                .Builder()
                .code(206)
                .addHeader("Content-Range", "bytes $first-$last/${bytes.size}")
                .body(Buffer().write(piece))
                .build()
        }
    }
}
