package io.github.lifeofaitor.kitapagon.tools.packagegenerator

import io.github.lifeofaitor.kitapagon.core.zim.TestArchives
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.RandomAccessFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith

class WikipediaCommandsTest {
    @TempDir
    lateinit var temporaryDirectory: File

    private val printed = mutableListOf<String>()
    private val commands = WikipediaCommands(print = { printed += it })

    // The ZIM file written with the official writer of openzim, shared by core:zim.
    private val testZim = TestArchives.file

    @Test
    fun writesTheTitlesOneByLine() {
        val list =
            File(
                temporaryDirectory,
                "lista.md",
            ).apply { writeText("## Artículos\n\n### Frío y agua\n\n- Hipotermia\n- Agua potable\n") }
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
        RandomAccessFile(large, "rw").use { it.setLength(EssentialLimits.MAX_BYTES + 1) }

        assertFailsWith<IllegalStateException> {
            commands.checkEssential(GeneratorCommand.CheckEssential(large, titlesFile("Hipotermia")))
        }
    }

    @Test
    fun refusesAFileThatIsNotAZim() {
        val broken = File(temporaryDirectory, "roto.zim").apply { writeText("<html>Error 502</html>") }

        assertFails { commands.checkEssential(GeneratorCommand.CheckEssential(broken, titlesFile("Hipotermia"))) }
    }

    private fun titlesFile(vararg titles: String): File =
        File(temporaryDirectory, "titulos.txt").apply { writeText(titles.joinToString("\n")) }
}
