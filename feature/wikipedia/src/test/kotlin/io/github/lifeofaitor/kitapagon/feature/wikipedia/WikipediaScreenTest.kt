package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class WikipediaScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun startsWithTheNoticeTheDateOfTheArticlesAndTheMainPage() {
        show(TestWikipedia())
        waitForText("Empezar por: Portada")

        composeRule.onNodeWithText("no es una fuente oficial", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("llama al 112", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Artículos del 2 de diciembre de 2026.").assertIsDisplayed()
        composeRule.onNodeWithText("no por las palabras de su texto", substring = true).assertIsDisplayed()
    }

    @Test
    fun findsTheArticlesByTheirTitleAndSaysWhenNoneHasIt() {
        show(TestWikipedia())
        waitForText("Empezar por: Portada")

        composeRule.onNodeWithText("Buscar un artículo por su título").performTextInput("agua")
        waitForText("Agua potable")
        composeRule.onNodeWithText("Buscar un artículo por su título").performTextReplacement("zzz")
        waitForText("Ningún artículo de la Wikipedia esencial tiene ese título.")
    }

    @Test
    fun anArticleOpensUnderTheNoticeAndGoesBackToTheSearch() {
        show(TestWikipedia())
        waitForText("Empezar por: Portada")
        composeRule.onNodeWithText("Buscar un artículo por su título").performTextInput("hipot")
        waitForText("Hipotermia")

        composeRule.onNodeWithText("Hipotermia").performClick()
        waitForText("Volver a la búsqueda")
        composeRule.onNodeWithText("no es una fuente oficial", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Volver a la búsqueda").performClick()
        waitForText("Hipotermia")
    }

    @Test
    fun theStartListsTheTopicsWithHowManyArticlesEachHas() {
        show(TestWikipedia())
        waitForText("Temas")

        scrollToText("Frío y calor (2)").assertIsDisplayed()
        scrollToText("Agua (2)").assertIsDisplayed()
        scrollToText("Química (1)").assertIsDisplayed()
        scrollToText("Todos los artículos, de la A a la Z (5)").assertIsDisplayed()
        composeRule.onAllNodesWithText("Electricidad", substring = true).assertCountEquals(0)
    }

    @Test
    fun aTopicListsItsArticlesAndGoesBackToTheTopics() {
        show(TestWikipedia())
        waitForText("Temas")

        scrollToText("Agua (2)").performClick()
        waitForText("Deshidratación")
        composeRule.onNodeWithText("Agua potable").assertIsDisplayed()
        composeRule.onNodeWithText("Volver a los temas").performClick()

        scrollToText("Frío y calor (2)").assertIsDisplayed()
    }

    @Test
    fun aPageOfTheIndexOpensAtItsBeginningAfterScrollingTheStart() {
        show(TestWikipedia())
        waitForText("Temas")

        scrollToText("Todos los artículos, de la A a la Z (5)").performClick()

        waitForText("Volver a los temas")
        composeRule.onNodeWithText("Volver a los temas").assertIsDisplayed()
    }

    @Test
    fun anArticleOpenedFromTheIndexGoesBackToItsPage() {
        show(TestWikipedia())
        waitForText("Temas")

        scrollToText("Todos los artículos, de la A a la Z (5)").performClick()
        waitForText("Ácido")
        scrollToText("Quemadura").performClick()
        waitForText("Volver a la búsqueda")
        composeRule.onNodeWithText("Volver a la búsqueda").performClick()

        waitForText("Todos los artículos, de la A a la Z")
        scrollToText("Ácido").assertIsDisplayed()
    }

    @Test
    fun theStartLeadsToTheOptionalPackages() {
        show(TestWikipedia())
        waitForText("Temas")

        scrollToText("Descargar más Wikipedia").performClick()

        assertEquals(1, openedPackages)
    }

    @Test
    fun withADownloadedPackageTheStartSaysWhatIsReadAndReadsAnother() {
        // Like a real package, it has no list of topics.
        val medicine =
            TestWikipedia(
                list = { throw IOException("no list") },
                kind = WikipediaKind.Package(MEDICINE, WikipediaPackageVolumes.PHONE),
            )
        show(shelfOf(TestWikipedia(), medicine))
        waitForText("Estás leyendo: Wikipedia esencial.")

        scrollToText("Leer otra Wikipedia").performClick()
        waitForText("¿Qué Wikipedia quieres leer?")
        composeRule.onNodeWithText("Medicina, sin imágenes").performClick()

        waitForText("Estás leyendo: Medicina, sin imágenes.")
        composeRule.onNodeWithText("Un paquete de Kiwix descargado en el móvil", substring = true).assertIsDisplayed()
        composeRule.onAllNodesWithText("Temas").assertCountEquals(0)
        composeRule.onAllNodesWithText("Empezar por", substring = true).assertCountEquals(0)
    }

    @Test
    fun withoutPackagesThereIsNoOtherWikipediaToRead() {
        show(TestWikipedia())
        waitForText("Temas")

        composeRule.onAllNodesWithText("Leer otra Wikipedia").assertCountEquals(0)
    }

    @Test
    fun saysWhenTheWikipediaCannotBeOpened() {
        show(TestWikipedia(failure = IOException("no file")))

        waitForText("No se puede abrir la Wikipedia esencial de la app.")
        composeRule.onNodeWithText("no es una fuente oficial", substring = true).assertIsDisplayed()
    }

    private var openedPackages = 0

    private fun show(source: WikipediaSource) = show(shelfOf(source))

    private fun show(shelf: WikipediaShelf) {
        val viewModel = WikipediaViewModel(shelf, Dispatchers.IO)
        composeRule.setContent { WikipediaScreen(viewModel, onOpenPackages = { openedPackages++ }) }
    }

    // The start is a list that builds its lines as it scrolls.
    private fun scrollToText(text: String): SemanticsNodeInteraction {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        return composeRule.onNodeWithText(text)
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(
            timeoutMillis = 5_000,
        ) { composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
}
