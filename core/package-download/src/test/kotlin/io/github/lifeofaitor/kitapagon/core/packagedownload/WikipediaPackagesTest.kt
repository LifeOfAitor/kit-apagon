package io.github.lifeofaitor.kitapagon.core.packagedownload

import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixFlavour
import io.github.lifeofaitor.kitapagon.core.packageformat.RemoteFile
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.MessageDigest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class WikipediaPackagesTest {
    @TempDir
    lateinit var temporaryDirectory: File

    private val server = MockWebServer().apply { start() }
    private val zim = Random(7).nextBytes(150_000)
    private val medicine by lazy { collectionAt(server.url("/zim/wikipedia_es_medicine_nopic_2026-10.zim").toString()) }
    private val phone by lazy {
        PackageVolume(
            "phone",
            File(temporaryDirectory, "phone/wikipedia"),
            isRemovable = false,
        )
    }
    private val card by lazy { PackageVolume("card", File(temporaryDirectory, "card/wikipedia"), isRemovable = true) }
    private val storage by lazy { WikipediaPackageStorage(listOf(phone, card)) }
    private val installer by lazy { WikipediaPackageInstaller(storage, VerifiedDownloader(HttpDownloads())) }

    @AfterEach
    fun stopServer() = server.close()

    @Test
    fun downloadsAPackageAndKeepsItOnceChecked() {
        server.dispatcher = BundleDispatcher(zim)

        val result = assertIs<WikipediaInstall.Installed>(installer.install(medicine, card, CountingTransfer()))

        val file = File(card.directory, "wikipedia_es_medicine_nopic_2026-10.zim")
        assertEquals(InstalledWikipediaPackage(medicine, file, "card"), result.installed)
        assertContentEquals(zim, file.readBytes())
        assertTrue(File(card.directory, "wikipedia_es_medicine_nopic_2026-10.zim.json").isFile)
        assertFalse(storage.partFileOf(medicine, card).exists())
    }

    // The description is read with the rules of the signed index, so a package lists only with an https address.
    @Test
    fun listsTheInstalledPackagesWithThePlaceWhereTheyAre() {
        val onPhone = installByHand(publishedMedicine, phone)
        val onCard =
            installByHand(
                publishedMedicine.copy(topic = "history", file = publishedMedicine.file.copy(url = HISTORY_URL)),
                card,
            )

        assertEquals(listOf(onPhone, onCard), storage.installed())
    }

    @Test
    fun resumesFromWhatAlreadyArrived() {
        server.dispatcher = BundleDispatcher(zim)
        card.directory.mkdirs()
        storage.partFileOf(medicine, card).writeBytes(zim.copyOf(100_000))

        assertIs<WikipediaInstall.Installed>(installer.install(medicine, card, CountingTransfer()))

        assertEquals("bytes=100000-149999", server.takeRequest().headers["Range"])
    }

    @Test
    fun aStoppedDownloadKeepsWhatArrivedAndIsNotListed() {
        server.dispatcher = BundleDispatcher(zim)

        assertEquals(WikipediaInstall.Stopped, installer.install(medicine, phone, CountingTransfer(stopAfterBytes = 1)))

        assertTrue(storage.partFileOf(medicine, phone).length() > 0)
        assertEquals(emptyList(), storage.installed())
    }

    @Test
    fun aDamagedFileIsNotKept() {
        server.dispatcher = BundleDispatcher(zim.copyOf().also { it[10] = (it[10] + 1).toByte() })

        assertEquals(
            WikipediaInstall.Failed(DownloadFailure.DAMAGED),
            installer.install(medicine, phone, CountingTransfer()),
        )

        assertFalse(storage.partFileOf(medicine, phone).exists())
        assertEquals(emptyList(), storage.installed())
    }

    @Test
    fun doesNotStartWhatDoesNotFitLeavingRoomToThePhone() {
        val reserved = WikipediaPackageStorage.RESERVED_BYTES
        val tight = PackageVolume("tight", File(temporaryDirectory, "tight"), false) { reserved + zim.size - 1 }
        val enough = PackageVolume("enough", File(temporaryDirectory, "enough"), false) { reserved + zim.size }
        val tightStorage = WikipediaPackageStorage(listOf(tight, enough))

        assertFalse(tightStorage.fits(medicine, tight))
        assertTrue(tightStorage.fits(medicine, enough))
        assertEquals(
            WikipediaInstall.NoRoom,
            WikipediaPackageInstaller(
                tightStorage,
                VerifiedDownloader(HttpDownloads()),
            ).install(medicine, tight, CountingTransfer()),
        )
        assertEquals(0, server.requestCount)
    }

    @Test
    fun whatAlreadyArrivedCountsAsRoomTaken() {
        val reserved = WikipediaPackageStorage.RESERVED_BYTES
        val volume = PackageVolume("half", File(temporaryDirectory, "half"), false) { reserved + zim.size / 2L }
        val halfStorage = WikipediaPackageStorage(listOf(volume))
        volume.directory.mkdirs()

        assertFalse(halfStorage.fits(medicine, volume))
        halfStorage.partFileOf(medicine, volume).writeBytes(zim.copyOf(zim.size / 2))
        assertTrue(halfStorage.fits(medicine, volume))
    }

    @Test
    fun deletesAPackageWithItsDescription() {
        server.dispatcher = BundleDispatcher(zim)
        val installed =
            assertIs<WikipediaInstall.Installed>(
                installer.install(medicine, phone, CountingTransfer()),
            ).installed

        storage.delete(installed)

        assertEquals(emptyList(), storage.installed())
        assertEquals(emptyList(), phone.directory.list()!!.toList())
    }

    @Test
    fun listsOnlyPackagesWithAMatchingDescription() {
        installByHand(publishedMedicine, phone)
        File(phone.directory, "sin_descripcion.zim").writeBytes(zim)
        File(phone.directory, "rota.zim").writeBytes(zim)
        File(phone.directory, "rota.zim.json").writeText("{ no es JSON")
        File(card.directory.apply { mkdirs() }, "wikipedia_es_medicine_nopic_2026-10.zim").writeBytes(zim.copyOf(10))
        File(card.directory, "wikipedia_es_medicine_nopic_2026-10.zim.json")
            .writeText(File(phone.directory, "wikipedia_es_medicine_nopic_2026-10.zim.json").readText())

        assertEquals(listOf("phone"), storage.installed().map { it.volumeId })
    }

    @Test
    fun usesOnlyThePlainNameOfTheFileAtKiwix() {
        assertEquals("wikipedia_es_medicine_nopic_2026-10.zim", WikipediaPackageStorage.fileNameOf(medicine))
        assertFailsWith<IllegalArgumentException> {
            WikipediaPackageStorage.fileNameOf(collectionAt("https://example.org/zim/"))
        }
        assertFailsWith<IllegalArgumentException> {
            WikipediaPackageStorage.fileNameOf(collectionAt("https://example.org/zim/wikipedia%20es.zim"))
        }
        assertFailsWith<IllegalArgumentException> {
            WikipediaPackageStorage.fileNameOf(collectionAt("https://example.org/notas.txt"))
        }
    }

    @Test
    fun readsTheFreeSpaceWhereTheFolderWillBe() {
        val asked = mutableListOf<File>()
        val volume =
            PackageVolume("phone", File(temporaryDirectory, "a/b/wikipedia"), false) {
                asked += it
                1L
            }

        assertEquals(1L, volume.freeBytes)
        assertEquals(listOf(temporaryDirectory), asked)
    }

    private val publishedMedicine by lazy { collectionAt(MEDICINE_URL) }

    private fun installByHand(
        collection: KiwixCollection,
        volume: PackageVolume,
    ): InstalledWikipediaPackage {
        volume.directory.mkdirs()
        val part = storage.partFileOf(collection, volume).apply { writeBytes(zim) }
        return checkNotNull(storage.install(collection, volume, part))
    }

    private fun collectionAt(url: String) =
        KiwixCollection(
            topic = "medicine",
            title = "Medicina",
            flavour = KiwixFlavour.NOPIC,
            period = "2026-10",
            file = RemoteFile(url, zim.size.toLong(), MessageDigest.getInstance("SHA-256").digest(zim).toHexString()),
        )

    private companion object {
        const val MEDICINE_URL = "https://download.kiwix.org/zim/wikipedia/wikipedia_es_medicine_nopic_2026-10.zim"
        const val HISTORY_URL = "https://download.kiwix.org/zim/wikipedia/wikipedia_es_history_nopic_2026-10.zim"
    }
}
