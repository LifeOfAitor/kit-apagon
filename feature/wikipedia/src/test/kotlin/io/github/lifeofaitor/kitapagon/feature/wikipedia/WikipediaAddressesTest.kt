package io.github.lifeofaitor.kitapagon.feature.wikipedia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.URI

class WikipediaAddressesTest {
    @Test
    fun givesEachEntryAnAddressInADomainThatNoServerCanHave() {
        assertEquals("https://wikipedia.invalid/Hipotermia", WikipediaAddresses.of("Hipotermia"))
        assertEquals("https://wikipedia.invalid/%C3%81cido", WikipediaAddresses.of("Ácido"))
    }

    @Test
    fun readsBackThePathOfAnyEntry() {
        val paths =
            listOf("Hipotermia", "Ácido", "_mw_/skins.vector.styles.css", "¿Qué es?", "100%_seguro", "A#B", "A B")

        paths.forEach { path -> assertEquals(path, WikipediaAddresses.pathOf(WikipediaAddresses.of(path))) }
    }

    @Test
    fun theLinksInsideAnArticleStayInTheArchive() {
        val article = URI(WikipediaAddresses.of("Hipotermia"))

        assertEquals("_mw_/estilo.css", WikipediaAddresses.pathOf(article.resolve("./_mw_/estilo.css").toString()))
        assertEquals("Agua_potable", WikipediaAddresses.pathOf(article.resolve("Agua_potable").toString()))
    }

    @Test
    fun anyOtherAddressIsOutsideTheArchive() {
        val outside =
            listOf(
                "https://es.wikipedia.org/wiki/Hipotermia",
                "http://wikipedia.invalid/Hipotermia",
                "file:///data/data/io.github.lifeofaitor.kitapagon/files/datos",
                "javascript:alert(1)",
                "mailto:alguien@example.org",
                "https://wiki pedia.invalid/",
                "",
            )

        outside.forEach { url -> assertNull(url, WikipediaAddresses.pathOf(url)) }
    }
}
