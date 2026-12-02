package io.github.lifeofaitor.kitapagon.tools.packagegenerator

import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixFlavour
import kotlin.test.Test
import kotlin.test.assertEquals

class KiwixCatalogueTest {
    @Test
    fun choosesTheNewestFileOfEveryCollectionInTheOrderOfTheApp() {
        val latest = KiwixCatalogue.latestOf(KIWIX_LISTING)

        assertEquals(
            listOf(
                "wikipedia_es_medicine_nopic_2026-10.zim",
                "wikipedia_es_medicine_maxi_2026-10.zim",
                "wikipedia_es_top_nopic_2026-11.zim",
                "wikipedia_es_all_nopic_2026-08.zim",
                "wikipedia_es_all_mini_2026-08.zim",
            ),
            latest.map { it.name },
        )
    }

    @Test
    fun givesEachFileItsSpanishNameAndItsAddressAtKiwix() {
        val medicine = KiwixCatalogue.latestOf(KIWIX_LISTING).first()

        assertEquals(
            KiwixFile("medicine", "Medicina", KiwixFlavour.NOPIC, "2026-10", "wikipedia_es_medicine_nopic_2026-10.zim"),
            medicine,
        )
        assertEquals("https://download.kiwix.org/zim/wikipedia/wikipedia_es_medicine_nopic_2026-10.zim", medicine.url)
    }

    @Test
    fun reportsTheTopicsThatHaveNoSpanishNameYet() {
        assertEquals(setOf("ray-charles"), KiwixCatalogue.unknownTopicsOf(KIWIX_LISTING))
        assertEquals(emptyList(), KiwixCatalogue.latestOf(KIWIX_LISTING).filter { it.topic == "ray-charles" })
    }

    @Test
    fun anEmptyListingGivesNoCollections() {
        assertEquals(emptyList(), KiwixCatalogue.latestOf("<html><body>Not found</body></html>"))
    }

    @Test
    fun namesEveryCollectionOnceAndOffersMedicineFirst() {
        assertEquals("medicine", KiwixCatalogue.TITLES.keys.first())
        assertEquals(
            KiwixCatalogue.TITLES.size,
            KiwixCatalogue.TITLES.values
                .toSet()
                .size,
        )
    }
}

/** A short copy of the shape of https://download.kiwix.org/zim/wikipedia/, with the cases that matter. */
val KIWIX_LISTING =
    """
    <html><body><pre>
    <a href="wikipedia_en_medicine_nopic_2026-10.zim">wikipedia_en_medicine_nopic_2026-10.zim</a>
    <a href="wikipedia_es_all_maxi_2024-05.zim.torrent">wikipedia_es_all_maxi_2024-05.zim.torrent</a>
    <a href="wikipedia_es_all_mini_2026-08.zim">wikipedia_es_all_mini_2026-08.zim</a>
    <a href="wikipedia_es_all_nopic_2026-08.zim">wikipedia_es_all_nopic_2026-08.zim</a>
    <a href="wikipedia_es_medicine_maxi_2026-10.zim">wikipedia_es_medicine_maxi_2026-10.zim</a>
    <a href="wikipedia_es_medicine_mini_2026-10.zim">wikipedia_es_medicine_mini_2026-10.zim</a>
    <a href="wikipedia_es_medicine_nopic_2026-09.zim">wikipedia_es_medicine_nopic_2026-09.zim</a>
    <a href="wikipedia_es_medicine_nopic_2026-10.zim">wikipedia_es_medicine_nopic_2026-10.zim</a>
    <a href="wikipedia_es_medicine_nopic_2026-10.zim.sha256">wikipedia_es_medicine_nopic_2026-10.zim.sha256</a>
    <a href="wikipedia_es_ray-charles_maxi_2026-01.zim">wikipedia_es_ray-charles_maxi_2026-01.zim</a>
    <a href="wikipedia_es_top_nopic_2026-11.zim">wikipedia_es_top_nopic_2026-11.zim</a>
    </pre></body></html>
    """.trimIndent()
