package io.github.lifeofaitor.kitapagon.core.zim

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ZimArchiveTest {
    private val archive = TestArchives.open()

    @AfterTest
    fun close() = archive.close()

    private fun text(path: String): String = String(archive.content(assertNotNull(archive.entry(path))), Charsets.UTF_8)

    @Test
    fun readsTheMetadataOfTheFile() {
        assertEquals(25, archive.entryCount)
        assertEquals("Prueba de Kit Apagón", archive.metadata("Title"))
        assertEquals("spa", archive.metadata("Language"))
        assertEquals("2026-12-02", archive.metadata("Date"))
        assertEquals("CC0-1.0", archive.metadata("License"))
        assertNull(archive.metadata("Nothing"))
    }

    @Test
    fun opensTheMainPage() {
        val main = assertNotNull(archive.mainPage())

        assertEquals("Portada", main.path)
        assertTrue(String(archive.content(main), Charsets.UTF_8).contains("<h1>Portada</h1>"))
    }

    @Test
    fun readsAnArticleByItsPathAndKnowsItsTitleAndType() {
        val entry = assertIs<ZimEntry.Content>(archive.entry("Agua_potable"))

        assertEquals("Agua potable", entry.title)
        assertEquals("text/html", entry.mimeType)
        assertTrue(text("Agua_potable").contains("<p>Agua apta para beber.</p>"))
        assertTrue(text("Ácido").contains("Sustancia que cede protones."))
        assertNull(archive.entry("No existe"))
    }

    @Test
    fun readsAnArticleThatSpansSeveralClustersWhole() {
        val article = text("Primeros_auxilios")

        assertEquals(8597, article.toByteArray(Charsets.UTF_8).size)
        assertTrue(article.contains("<p>Paso 1: mantén la calma"))
        assertTrue(
            article.endsWith("<p>Paso 120: mantén la calma, comprueba si respira y llama al 112.</p></body></html>"),
        )
    }

    @Test
    fun readsTheResourcesOfThePagesFromCompressedAndUncompressedClusters() {
        val picture = archive.content(assertNotNull(archive.entry("icono.png")))

        assertEquals("body { font-family: sans-serif; }", text("estilo.css"))
        assertEquals(71, picture.size)
        assertContentEquals(
            byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte()),
            picture.copyOf(4),
        )
    }

    @Test
    fun followsARedirectToItsArticle() {
        val redirect = assertIs<ZimEntry.Redirect>(archive.entry("Hipotérmico"))

        assertEquals("Hipotermia", archive.resolve(redirect).path)
        assertTrue(String(archive.content(redirect), Charsets.UTF_8).contains("Descenso de la temperatura"))
    }

    @Test
    fun aClusterLargerThanTheLimitIsRefusedInsteadOfFillingTheMemory() {
        TestArchives.open(ZimLimits(maxClusterBytes = 1024)).use { limited ->
            val article = assertNotNull(limited.entry("Primeros_auxilios"))

            kotlin.test.assertFailsWith<ZimFormatException> { limited.content(article) }
        }
    }
}
