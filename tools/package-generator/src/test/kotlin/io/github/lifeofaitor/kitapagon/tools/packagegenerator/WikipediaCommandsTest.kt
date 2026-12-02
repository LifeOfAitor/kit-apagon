package io.github.lifeofaitor.kitapagon.tools.packagegenerator

import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixFlavour
import io.github.lifeofaitor.kitapagon.core.packageformat.RemoteFile
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndexJson
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.RandomAccessFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WikipediaCommandsTest {
    @TempDir
    lateinit var temporaryDirectory: File

    private val printed = mutableListOf<String>()
    private val kiwix = FakeKiwixDownloads()
    private val commands = WikipediaCommands(print = { printed += it }, kiwix = kiwix)

    // Tests run from the folder of the module; this is the ZIM file written with the official writer of openzim.
    private val testZim = File("../../core/zim/src/test/resources/prueba.zim")

    @Test
    fun readsTheTitlesOfTheArticlesSectionOnly() {
        val list =
            """
            # Wikipedia esencial

            ## Criterio

            - Not a title: part of the criteria.

            ## Artículos (3)

            ### Primeros auxilios (2)

            - Primeros auxilios
            - Agua potable

            ### Frío (1)

            - Hipotermia

            ## Notas

            - Not a title either.
            """.trimIndent()

        assertEquals(listOf("Primeros auxilios", "Agua potable", "Hipotermia"), EssentialList.titlesOf(list))
    }

    @Test
    fun refusesABrokenList() {
        assertFailsWith<IllegalArgumentException> { EssentialList.titlesOf("# Sin artículos\n\n- Hipotermia") }
        assertFailsWith<IllegalArgumentException> { EssentialList.titlesOf("## Artículos\n\nNada.") }
        assertFailsWith<IllegalArgumentException> { EssentialList.titlesOf("## Artículos\n\n- Hipotermia\n- ") }
        assertFailsWith<IllegalArgumentException> {
            EssentialList.titlesOf("## Artículos\n\n- Hipotermia\n- Hipotermia")
        }
        assertFailsWith<IllegalArgumentException> { EssentialList.titlesOf("## Artículos (3)\n\n- Hipotermia") }
    }

    @Test
    fun theApprovedListHasAsManyTitlesAsItsHeadingSays() {
        val list = File("../../docs/wikipedia-esencial.md").readText()

        val declared =
            Regex("""## Artículos \((\d+)\)""")
                .find(list)
                ?.groupValues
                ?.get(1)
                ?.toInt()

        val titles = EssentialList.titlesOf(list)

        assertEquals(declared, titles.size)
        assertTrue(titles.none { it.contains('_') }, "Titles are written with spaces, as in the Wikipedia")
    }

    @Test
    fun writesTheTitlesOneByLine() {
        val list =
            File(
                temporaryDirectory,
                "lista.md",
            ).apply { writeText("## Artículos\n\n- Hipotermia\n- Agua potable\n") }
        val output = File(temporaryDirectory, "titulos.txt")

        commands.essentialTitles(GeneratorCommand.EssentialTitles(list, output))

        assertEquals("Hipotermia\nAgua potable\n", output.readText())
        assertEquals("titles: 2", printed.single())
    }

    @Test
    fun acceptsAFileWithEveryArticleOfTheList() {
        val titles = titlesFile("Hipotermia", "Agua potable", "Primeros auxilios", "Ácido", "")

        commands.checkEssential(GeneratorCommand.CheckEssential(testZim, titles))

        assertEquals("articles: 4\nsize: ${testZim.length()}", printed.single())
    }

    @Test
    fun aTitleThatRedirectsToAnArticleIsThere() {
        commands.checkEssential(GeneratorCommand.CheckEssential(testZim, titlesFile("Hipotérmico")))

        assertEquals("articles: 1\nsize: ${testZim.length()}", printed.single())
    }

    @Test
    fun refusesAFileThatMissesAnArticleOrHasAResourceInsteadOfIt() {
        val error =
            assertFailsWith<IllegalStateException> {
                commands.checkEssential(
                    GeneratorCommand.CheckEssential(testZim, titlesFile("Hipotermia", "Pan", "estilo.css")),
                )
            }

        assertEquals("The essential Wikipedia misses 2 articles: [Pan, estilo.css]", error.message)
        assertEquals(emptyList(), printed)
    }

    @Test
    fun refusesAFileLargerThanTheLimitOfTheDecision() {
        val large = File(temporaryDirectory, "grande.zim")
        RandomAccessFile(large, "rw").use { it.setLength(EssentialList.MAX_BYTES + 1) }

        assertFailsWith<IllegalStateException> {
            commands.checkEssential(GeneratorCommand.CheckEssential(large, titlesFile("Hipotermia")))
        }
    }

    @Test
    fun refusesAFileThatIsNotAZim() {
        val broken = File(temporaryDirectory, "roto.zim").apply { writeText("<html>Error 502</html>") }

        assertFails { commands.checkEssential(GeneratorCommand.CheckEssential(broken, titlesFile("Hipotermia"))) }
    }

    @Test
    fun writesTheCollectionsOfKiwixWithTheirSizeAndHash() {
        kiwix.answerFor(KIWIX_LISTING)
        val output = File(temporaryDirectory, "colecciones.json")

        commands.kiwixCollections(GeneratorCommand.KiwixCollections(output))

        val written = WikipediaIndexJson.parseOrNull(Json.parseToJsonElement(output.readText()))
        assertNull(written?.essential)
        assertEquals(5, written?.collections?.size)
        val medicine = written?.collections?.first()
        assertEquals(KiwixFlavour.NOPIC, medicine?.flavour)
        assertEquals(
            RemoteFile(
                "https://download.kiwix.org/zim/wikipedia/wikipedia_es_medicine_nopic_2026-10.zim",
                kiwix.sizeOf("wikipedia_es_medicine_nopic_2026-10.zim"),
                kiwix.hashOf("wikipedia_es_medicine_nopic_2026-10.zim"),
            ),
            medicine?.file,
        )
        assertEquals(listOf("collections: 5", "unknown topics: [ray-charles]"), printed)
    }

    @Test
    fun refusesACollectionWithoutAValidHash() {
        kiwix.answerFor(KIWIX_LISTING)
        kiwix.brokenHashes = true

        assertFailsWith<IllegalArgumentException> {
            commands.kiwixCollections(GeneratorCommand.KiwixCollections(File(temporaryDirectory, "colecciones.json")))
        }
    }

    private fun titlesFile(vararg titles: String): File =
        File(temporaryDirectory, "titulos.txt").apply { writeText(titles.joinToString("\n")) }

    private class FakeKiwixDownloads : KiwixDownloads {
        private var listing = ""
        var brokenHashes = false

        fun answerFor(listing: String) {
            this.listing = listing
        }

        fun sizeOf(name: String): Long = 1_000L + name.length

        // Kiwix writes the hash, two spaces and the name, as sha256sum does.
        fun hashOf(name: String): String =
            java.security.MessageDigest
                .getInstance("SHA-256")
                .digest(name.toByteArray())
                .toHexString()

        override fun text(url: String): String =
            when {
                url == KiwixCatalogue.LISTING_ADDRESS -> {
                    listing
                }

                brokenHashes -> {
                    "<html>Not found</html>"
                }

                url.endsWith(".sha256") -> {
                    url.substringAfterLast('/').removeSuffix(".sha256").let {
                        "${hashOf(it).uppercase()}  $it\n"
                    }
                }

                else -> {
                    error("Unexpected request: $url")
                }
            }

        override fun size(url: String): Long = sizeOf(url.substringAfterLast('/'))
    }
}
