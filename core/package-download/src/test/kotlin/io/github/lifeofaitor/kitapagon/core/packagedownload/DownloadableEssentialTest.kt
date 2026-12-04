package io.github.lifeofaitor.kitapagon.core.packagedownload

import io.github.lifeofaitor.kitapagon.core.packageformat.PublishedFile
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndex
import io.github.lifeofaitor.kitapagon.core.packageformat.essentialWikipedia
import io.github.lifeofaitor.kitapagon.core.packageformat.municipalityList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DownloadableEssentialTest {
    private val essential = essentialWikipedia(generatedOn = "2026-11-02")

    @Test
    fun isDownloadedFromTheAddressesOfTheDetailsOfTheList() {
        val downloadable =
            checkNotNull(DownloadableEssential.of(municipalityList(wikipedia = WikipediaIndex(essential, emptyList()))))

        assertEquals(
            DownloadableEssential(
                essential,
                listOf("https://example.org/kit-apagon-datos/2026-12-01/wikipedia-esencial-2026-11-02.zim"),
            ),
            downloadable,
        )
        assertEquals(DownloadSource(downloadable.urls, 0, 4_260_576, "d".repeat(64)), downloadable.source)
    }

    @Test
    fun aListWithoutAnEssentialWikipediaHasNothingToDownload() {
        assertNull(DownloadableEssential.of(municipalityList()))
        assertNull(DownloadableEssential.of(municipalityList(wikipedia = WikipediaIndex(null, emptyList()))))
    }

    @Test
    fun onlyAZimFileIsTakenForTheEssentialWikipedia() {
        val notAZimFile = essential.copy(file = PublishedFile("wikipedia-esencial.tar", 10, "d".repeat(64)))

        assertNull(DownloadableEssential.of(municipalityList(wikipedia = WikipediaIndex(notAZimFile, emptyList()))))
    }

    @Test
    fun theBackgroundJobGetsBackWhatItWasGiven() {
        val target = DownloadableEssential(essential, listOf("https://example.org/a.zim", "https://example.net/a.zim"))

        assertEquals(target, DownloadableEssentialJson.parseOrNull(DownloadableEssentialJson.write(target)))
    }

    @Test
    fun readsNothingItDidNotWrite() {
        val written = DownloadableEssentialJson.write(DownloadableEssential(essential, listOf("https://example.org/a")))

        assertNull(DownloadableEssentialJson.parseOrNull("not json"))
        assertNull(DownloadableEssentialJson.parseOrNull("[]"))
        assertNull(DownloadableEssentialJson.parseOrNull(written.replace("\"https://example.org/a\"", "")))
        assertNull(DownloadableEssentialJson.parseOrNull(written.replace("\"https://example.org/a\"", "7")))
        assertNull(DownloadableEssentialJson.parseOrNull(written.replace("\"generated_on\"", "\"date\"")))
    }
}
