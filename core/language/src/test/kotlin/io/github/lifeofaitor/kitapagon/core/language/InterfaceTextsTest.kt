package io.github.lifeofaitor.kitapagon.core.language

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Compares the interface texts of every module in the two languages of the app (decision 0029). */
class InterfaceTextsTest {
    private val modules =
        File(
            System.getProperty("kitapagon.repository") ?: error("The Gradle build sets it; run the tests with Gradle."),
        ).walkTopDown()
            .onEnter { it.name !in SKIPPED_DIRECTORIES }
            .filter { it.path.endsWith("src/main/res/values/strings.xml") }
            .map { spanish -> ModuleTexts(spanish, File(spanish.path.replace("/values/", "/values-eu/"))) }
            .toList()

    @Test
    fun everyModuleWithTextsIsFound() {
        assertTrue(modules.size >= MODULES_WITH_TEXTS, "Only ${modules.size} modules with texts were found.")
    }

    @Test
    fun everyTextIsInTheTwoLanguages() =
        modules.forEach { module ->
            assertTrue(module.basque.isFile, "Missing ${module.basque}")
            assertEquals(textsOf(module.spanish).keys, textsOf(module.basque).keys, "${module.basque}")
        }

    // A placeholder lost in a translation hides a size or a date, and one too many closes the app.
    @Test
    fun everyTranslationKeepsThePlaceholders() =
        forEachPair { name, spanish, basque -> assertEquals(placeholdersOf(spanish), placeholdersOf(basque), name) }

    // The emergency number, the limits and the addresses are the same in every language.
    @Test
    fun everyTranslationKeepsTheNumbersAndTheAddresses() =
        forEachPair { name, spanish, basque ->
            assertEquals(figuresOf(spanish), figuresOf(basque), name)
            assertEquals(addressesOf(spanish), addressesOf(basque), name)
        }

    @Test
    fun whatIsTheSameInBothLanguagesIsSoOnPurpose() {
        val unchanged = mutableSetOf<String>()
        forEachPair { name, spanish, basque -> if (spanish == basque) unchanged += name }

        assertEquals(SAME_IN_BOTH_LANGUAGES, unchanged)
    }

    private fun forEachPair(check: (name: String, spanish: String, basque: String) -> Unit) =
        modules.forEach { module ->
            val basque = textsOf(module.basque)
            textsOf(module.spanish).forEach { (name, text) -> check(name, text, basque[name].orEmpty()) }
        }

    /** The texts by name; each form of a plural is a text of its own, such as "mesh_nearby/one". */
    private fun textsOf(file: File): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val strings =
            document.elements("string").filter { it.getAttribute("translatable") != "false" }.map {
                it.getAttribute("name") to it.textContent
            }
        val plurals =
            document.elements("plurals").flatMap { plural ->
                plural.elements("item").map { item ->
                    "${plural.getAttribute("name")}/${item.getAttribute("quantity")}" to item.textContent
                }
            }
        return (strings + plurals).toMap()
    }

    private fun org.w3c.dom.Document.elements(tag: String): List<Element> = documentElement.elements(tag)

    private fun Element.elements(tag: String): List<Element> {
        val found = getElementsByTagName(tag)
        return (0 until found.length).map { found.item(it) as Element }
    }

    private fun placeholdersOf(text: String) =
        PLACEHOLDER
            .findAll(text)
            .map { it.value }
            .sorted()
            .toList()

    private fun figuresOf(text: String) =
        FIGURE
            .findAll(text.replace(PLACEHOLDER, "").replace(ADDRESS, ""))
            .map { it.value }
            .sorted()
            .toList()

    // The page of a licence exists in each language: ".../deed.es" and ".../deed.eu".
    private fun addressesOf(text: String) =
        ADDRESS
            .findAll(text)
            .map { it.value.removeSuffix(".es").removeSuffix(".eu") }
            .sorted()
            .toList()

    private class ModuleTexts(
        val spanish: File,
        val basque: File,
    )

    private companion object {
        const val MODULES_WITH_TEXTS = 7
        val SKIPPED_DIRECTORIES = setOf("build", ".git", ".gradle", "node_modules")
        val PLACEHOLDER = Regex("""%(?:\d+\$)?[sd]""")
        val ADDRESS = Regex("""https?://[^\s),]+[^\s),.]""")
        val FIGURE = Regex("""\d+(?:[.,]\d+)*""")

        // Names, credits and marks that are written the same way in Spanish and in Basque.
        val SAME_IN_BOTH_LANGUAGES =
            setOf(
                "choose_municipality_and_province",
                "home_open_map",
                "map_attribution",
                "map_view_map",
                "places_group_title",
            )
    }
}
