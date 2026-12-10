package io.github.lifeofaitor.kitapagon.feature.wikipedia

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class ArticleStylesTest {
    @Test
    fun theStylesGoAtTheEndOfTheHead() {
        val page = "<html><head><title>Hipotermia</title></head><body><p>Texto</p></body></html>"

        val served = String(ArticleStyles.addedTo(page.toByteArray(Charsets.UTF_8), STYLE), Charsets.UTF_8)

        assertEquals(
            "<html><head><title>Hipotermia</title>$STYLE</head><body><p>Texto</p></body></html>",
            served,
        )
    }

    // mwoffliner may write a page in another charset; the bytes around the styles must not change.
    @Test
    fun theRestOfThePageKeepsItsBytesWhateverItsCharset() {
        listOf(Charsets.UTF_8, Charsets.ISO_8859_1).forEach { charset ->
            val head = "<head><title>Congelación</title>".toByteArray(charset)
            val rest = "</head><p>Ácido</p>".toByteArray(charset)

            assertArrayEquals(
                head + STYLE.toByteArray(Charsets.US_ASCII) + rest,
                ArticleStyles.addedTo(head + rest, STYLE),
            )
        }
    }

    @Test
    fun aPageWithoutAHeadStaysAsItIs() {
        val page = "<p>Sin cabecera</p>".toByteArray(Charsets.UTF_8)

        assertArrayEquals(page, ArticleStyles.addedTo(page, STYLE))
    }

    private companion object {
        const val STYLE = "<style>p{color:red}</style>"
    }
}
