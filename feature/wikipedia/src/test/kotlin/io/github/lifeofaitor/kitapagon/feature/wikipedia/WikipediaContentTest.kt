package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.zim.FileZimSource
import io.github.lifeofaitor.kitapagon.core.zim.TestArchives
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WikipediaContentTest {
    // The zstd of the app, where the tests run: its classes are the same on the phone.
    private val archive = ZimArchive.open(FileZimSource(TestArchives.file), ZstdJniDecompressor)
    private val content = WikipediaContent(archive)

    @After
    fun close() = archive.close()

    private fun found(path: String): WikipediaResponse.Found =
        content.respond(WikipediaAddresses.of(path)) as WikipediaResponse.Found

    @Test
    fun servesAnArticleAsUtf8Html() {
        val article = found("Hipotermia")

        assertEquals("text/html", article.mimeType)
        assertEquals("utf-8", article.charset)
        assertTrue(String(article.bytes, Charsets.UTF_8).contains("Descenso de la temperatura del cuerpo."))
    }

    // The test file does not say it has no pictures; the essential Wikipedia does (EssentialWikipediaInTheAppTest).
    @Test
    fun theArticlesOfAnArchiveWithPicturesOnlyGetTheirTitleShown() {
        val article = found("Hipotermia")
        val original = archive.content(checkNotNull(archive.entry("Hipotermia")))

        assertArrayEquals(ArticleStyles.addedTo(original, ArticleStyles.TITLE_SHOWN), article.bytes)
        assertFalse(String(article.bytes, Charsets.UTF_8).contains(PicturePlaceholders.HIDING_STYLE))
    }

    @Test
    fun servesTheStylesAndPicturesOfThePages() {
        val style = found("estilo.css")
        val icon = found("icono.png")

        assertEquals("text/css", style.mimeType)
        assertEquals("image/png", icon.mimeType)
        assertNull(icon.charset)
        assertArrayEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47), icon.bytes.copyOfRange(0, 4))
    }

    @Test
    fun anArticleUnderAnotherTitleIsServedAtThatAddress() {
        assertTrue(String(found("Hipotérmico").bytes, Charsets.UTF_8).contains("<h1>Hipotermia</h1>"))
    }

    @Test
    fun anArticleThatIsNotInTheArchiveIsMissing() {
        assertEquals(WikipediaResponse.Missing, content.respond(WikipediaAddresses.of("Pan")))
    }

    @Test
    fun nothingOutsideTheArchiveIsServed() {
        assertEquals(WikipediaResponse.Refused, content.respond("https://es.wikipedia.org/wiki/Hipotermia"))
        assertEquals(WikipediaResponse.Refused, content.respond("file:///etc/hosts"))
    }

    @Test
    fun aRequestAfterTheScreenClosedTheFileGetsNothing() {
        archive.close()

        assertEquals(WikipediaResponse.Missing, content.respond(WikipediaAddresses.of("Hipotermia")))
    }

    @Test
    fun readsTheCharacterSetMwofflinerWritesAndOtherwiseTakesUtf8ForTexts() {
        assertEquals("text/html" to "iso-8859-1", contentTypeOf("text/html; charset=iso-8859-1"))
        assertEquals("text/javascript" to "utf-8", contentTypeOf("text/javascript"))
        assertEquals("image/svg+xml" to null, contentTypeOf("image/svg+xml"))
    }
}
