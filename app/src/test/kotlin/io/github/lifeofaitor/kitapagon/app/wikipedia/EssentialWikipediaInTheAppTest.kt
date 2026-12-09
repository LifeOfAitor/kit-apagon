package io.github.lifeofaitor.kitapagon.app.wikipedia

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.documents.EssentialWikipediaList
import io.github.lifeofaitor.kitapagon.feature.wikipedia.BundledEssentialWikipedia
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaAddresses
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaContent
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Properties

/** The essential Wikipedia the build puts among the assets opens in place, as the screen opens it. */
@RunWith(AndroidJUnit4::class)
class EssentialWikipediaInTheAppTest {
    private val assets = ApplicationProvider.getApplicationContext<Context>().assets

    @Test
    fun theAppOpensTheEssentialWikipediaItCarries() {
        BundledEssentialWikipedia(assets).open().use { archive ->
            val firstAid = checkNotNull(archive.entry("Primeros_auxilios"))

            assertEquals("Primeros_auxilios", archive.mainPage()?.path)
            assertEquals("spa", archive.metadata("Language"))
            assertTrue(String(archive.content(firstAid), Charsets.UTF_8).contains("Primeros auxilios"))
            assertEquals(listOf("Hipotermia"), archive.searchTitles("hipoterm", 1).map { it.title })
        }
    }

    // An update is offered only when the signed list has an essential Wikipedia from a later day than this file says.
    @Test
    fun theEssentialWikipediaItCarriesSaysTheDayOfItsRelease() {
        val properties = Properties().apply { File("wikipedia-esencial.properties").inputStream().use(::load) }
        val release = properties.getProperty("url").substringAfterLast("/wikipedia-esencial-").removeSuffix(".zim")

        BundledEssentialWikipedia(assets).open().use { archive -> assertEquals(release, archive.metadata("Date")) }
    }

    // It is written without pictures, and each one left an empty frame of its size at the top of the article.
    // mwoffliner hides the title of the main page, and the app shows it again.
    @Test
    fun theMainPageOfTheEssentialWikipediaShowsItsTitle() {
        BundledEssentialWikipedia(assets).open().use { archive ->
            val firstAid = WikipediaContent(archive).respond(WikipediaAddresses.of("Primeros_auxilios"))

            val page = String((firstAid as WikipediaResponse.Found).bytes, Charsets.UTF_8)
            val style = page.indexOf("<style id=\"title-shown\">")
            assertTrue(page.contains("<h1 id=\"firstHeading\""))
            assertTrue(style >= 0 && style < page.indexOf("</head>"))
        }
    }

    @Test
    fun theArticlesOfTheEssentialWikipediaHideTheFramesOfTheirMissingPictures() {
        BundledEssentialWikipedia(assets).open().use { archive ->
            val firstAid = WikipediaContent(archive).respond(WikipediaAddresses.of("Primeros_auxilios"))

            val page = String((firstAid as WikipediaResponse.Found).bytes, Charsets.UTF_8)
            val style = page.indexOf("<style id=\"picture-placeholders-hidden\">")
            assertTrue(style >= 0 && style < page.indexOf("</head>"))
        }
    }

    @Test
    fun theAppCarriesTheApprovedListThatMakesTheIndex() {
        val topics = EssentialWikipediaList.topicsOf(BundledEssentialWikipedia(assets).list())

        assertEquals("Primeros auxilios y urgencias", topics.first().name)
        assertTrue(topics.first().titles.contains("Primeros auxilios"))
    }
}
