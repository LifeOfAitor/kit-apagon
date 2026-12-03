package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.zim.FileZimSource
import io.github.lifeofaitor.kitapagon.core.zim.TestArchives
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class WikipediaScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val testArchive = WikipediaOpener { ZimArchive.open(FileZimSource(TestArchives.file), ZstdJniDecompressor) }

    @Test
    fun startsWithTheNoticeTheDateOfTheArticlesAndTheMainPage() {
        show(testArchive)
        waitForText("Empezar por: Portada")

        composeRule.onNodeWithText("no es una fuente oficial", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("llama al 112", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Artículos del 2 de diciembre de 2026.").assertIsDisplayed()
        composeRule.onNodeWithText("no por las palabras de su texto", substring = true).assertIsDisplayed()
    }

    @Test
    fun findsTheArticlesByTheirTitleAndSaysWhenNoneHasIt() {
        show(testArchive)
        waitForText("Empezar por: Portada")

        composeRule.onNodeWithText("Buscar un artículo por su título").performTextInput("agua")
        waitForText("Agua potable")
        composeRule.onNodeWithText("Buscar un artículo por su título").performTextReplacement("zzz")
        waitForText("Ningún artículo de la Wikipedia esencial tiene ese título.")
    }

    @Test
    fun anArticleOpensUnderTheNoticeAndGoesBackToTheSearch() {
        show(testArchive)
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
    fun saysWhenTheWikipediaCannotBeOpened() {
        show { throw IOException("no file") }

        waitForText("No se puede abrir la Wikipedia esencial de la app.")
        composeRule.onNodeWithText("no es una fuente oficial", substring = true).assertIsDisplayed()
    }

    private fun show(opener: WikipediaOpener) {
        val viewModel = WikipediaViewModel(opener, Dispatchers.IO)
        composeRule.setContent { WikipediaScreen(viewModel) }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(
            timeoutMillis = 5_000,
        ) { composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
}
