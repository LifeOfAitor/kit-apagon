package io.github.lifeofaitor.kitapagon.feature.wikipedia

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PicturePlaceholdersTest {
    @Test
    fun anArchiveTaggedWithoutPicturesLeavesThemOut() {
        assertTrue(PicturePlaceholders.areLeftOut("wikipedia;_category:wikipedia;_pictures:no;_videos:no"))
        assertTrue(PicturePlaceholders.areLeftOut("_pictures:no"))
    }

    @Test
    fun anyOtherArchiveKeepsItsPictures() {
        assertFalse(PicturePlaceholders.areLeftOut(null))
        assertFalse(PicturePlaceholders.areLeftOut(""))
        assertFalse(PicturePlaceholders.areLeftOut("wikipedia;_pictures:yes;_videos:no"))
        assertFalse(PicturePlaceholders.areLeftOut("wikipedia;_pictures:no_really"))
    }

    @Test
    fun theStyleGoesAtTheEndOfTheHead() {
        val page = "<html><head><title>Hipotermia</title></head><body><p>Texto</p></body></html>"

        val served = String(PicturePlaceholders.hiddenIn(page.toByteArray(Charsets.UTF_8)), Charsets.UTF_8)

        assertEquals(
            "<html><head><title>Hipotermia</title>${PicturePlaceholders.HIDING_STYLE}</head>" +
                "<body><p>Texto</p></body></html>",
            served,
        )
    }

    // mwoffliner may write a page in another charset; the bytes around the style must not change.
    @Test
    fun theRestOfThePageKeepsItsBytesWhateverItsCharset() {
        val style = PicturePlaceholders.HIDING_STYLE.toByteArray(Charsets.US_ASCII)

        listOf(Charsets.UTF_8, Charsets.ISO_8859_1).forEach { charset ->
            val head = "<head><title>Congelación</title>".toByteArray(charset)
            val rest = "</head><p>Ácido</p>".toByteArray(charset)

            assertArrayEquals(head + style + rest, PicturePlaceholders.hiddenIn(head + rest))
        }
    }

    @Test
    fun aPageWithoutAHeadStaysAsItIs() {
        val page = "<p>Sin cabecera</p>".toByteArray(Charsets.UTF_8)

        assertArrayEquals(page, PicturePlaceholders.hiddenIn(page))
    }
}
