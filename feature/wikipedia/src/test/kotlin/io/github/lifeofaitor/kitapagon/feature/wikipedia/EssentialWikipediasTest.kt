package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.packagedownload.EssentialWikipediaStorage
import io.github.lifeofaitor.kitapagon.core.zim.TestArchives
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class EssentialWikipediasTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val carried = TestWikipedia()
    private val storage by lazy { EssentialWikipediaStorage(temporaryFolder.newFolder("wikipedia-esencial")) }

    @Test
    fun readsTheOneTheAppCarriesUntilANewerOneIsDownloaded() {
        val wikipedias = EssentialWikipedias(carried, storage) { "2026-12-03" }

        assertEquals(DatedWikipedia(carried, "2026-12-03"), wikipedias.newest())
    }

    @Test
    fun readsTheDownloadedOneWhenItIsNewer() {
        val downloaded = downloadedFile("wikipedia-esencial-2027-01-02.zim")
        val wikipedias = EssentialWikipedias(carried, storage, datesOf("2026-12-03", "2027-01-02"))

        val newest = wikipedias.newest()

        assertEquals(DatedWikipedia(DownloadedEssentialWikipedia(downloaded, carried), "2027-01-02"), newest)
        assertTrue(downloaded.exists())
    }

    // After an update of the app, the one it carries can be newer than the one downloaded before.
    @Test
    fun deletesADownloadedOneThatIsNotNewerThanTheOneTheAppCarries() {
        val older = downloadedFile("wikipedia-esencial-2026-11-02.zim")
        val wikipedias = EssentialWikipedias(carried, storage, datesOf("2026-12-03", "2026-11-02"))

        assertEquals(DatedWikipedia(carried, "2026-12-03"), wikipedias.newest())
        assertFalse(older.exists())
    }

    @Test
    fun readsTheDatesFromTheFiles() {
        val sameDay = downloadedFile("wikipedia-esencial-2026-12-02.zim").apply { writeBytes(TestArchives.bytes) }

        val newest = EssentialWikipedias(carried, storage).newest()

        assertEquals(DatedWikipedia(carried, "2026-12-02"), newest)
        assertFalse(sameDay.exists())
    }

    @Test
    fun aDownloadedFileThatCannotBeReadIsDeleted() {
        val damaged = downloadedFile("wikipedia-esencial-2027-01-02.zim").apply { writeText("not a ZIM file") }

        val newest = EssentialWikipedias(carried, storage).newest()

        assertEquals(carried, newest.source)
        assertFalse(damaged.exists())
    }

    @Test
    fun theDownloadedOneIsReadWithTheListTheAppCarries() {
        val downloaded = DownloadedEssentialWikipedia(TestArchives.file, carried)

        downloaded.open().use { archive -> assertEquals("2026-12-02", archive.metadata("Date")) }
        assertEquals(TEST_LIST, downloaded.list())
        assertEquals(WikipediaKind.Essential, downloaded.kind)
    }

    @Test
    fun withoutAFileThereIsNoDate() {
        assertNull(generatedOnOrNull(DownloadedEssentialWikipedia(File(temporaryFolder.root, "none.zim"), carried)))
    }

    private fun downloadedFile(name: String) = File(storage.directory, name).apply { writeText("downloaded") }

    // The one the app carries is dated [carriedOn]; every downloaded one, [downloadedOn].
    private fun datesOf(
        carriedOn: String,
        downloadedOn: String,
    ): (WikipediaSource) -> String? = { source -> if (source == carried) carriedOn else downloadedOn }
}
