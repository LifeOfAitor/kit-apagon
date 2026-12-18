package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.height
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.IOException
import kotlin.math.roundToInt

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

    // A phone sideways with the largest text of Android 10, as on the Moto G7 Plus: the keyboard that opens when the
    // field is touched leaves little more than the field, and the notice above it squeezed the field until it could
    // not be seen.
    @Test
    @Config(qualifiers = "w640dp-h360dp")
    fun sidewaysWithTheKeyboardOpenTheSearchFieldKeepsItsWholeHeight() {
        RuntimeEnvironment.setFontScale(LARGEST_FONT_SCALE_OF_ANDROID_10)
        var heightAboveTheKeyboard by mutableStateOf(Dp.Unspecified)
        val viewModel = WikipediaViewModel({ TestWikipedia() }, Dispatchers.IO, SavedStateHandle())
        composeRule.setContent { WikipediaScreen(viewModel, Modifier.height(heightAboveTheKeyboard)) }
        waitForText("Buscar un artículo por su título")
        val field = composeRule.onNode(hasSetTextAction())

        field.performClick()
        heightAboveTheKeyboard = HEIGHT_ABOVE_THE_KEYBOARD_SIDEWAYS

        field.assertHeightIsAtLeast(OutlinedTextFieldDefaults.MinHeight).assertIsDisplayed()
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

    // Above the article, the notice and the button left it a single line with the largest text (2026-12-18).
    @Test
    @Config(qualifiers = "w640dp-h360dp")
    fun sidewaysWithTheLargestTextTheArticleHasMostOfTheHeight() {
        RuntimeEnvironment.setFontScale(LARGEST_FONT_SCALE)
        val viewModel = WikipediaViewModel({ TestWikipedia() }, Dispatchers.IO, SavedStateHandle())
        viewModel.open("Hipotermia")
        composeRule.setContent { WikipediaScreen(viewModel) }
        waitForText("Volver a la búsqueda")

        composeRule.runOnIdle {
            val decorView = composeRule.activity.window.decorView
            // Robolectric gives its web view no size, but Compose does give it to the view that holds it.
            val article = decorView.firstWebView().parent as View
            val articleShare = article.height.toFloat() / decorView.height
            assertTrue("The article takes $articleShare of the height", articleShare > MOST_OF_THE_HEIGHT)
        }
        composeRule.onNodeWithText("no es una fuente oficial", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Volver a la búsqueda").assertIsDisplayed()
    }

    // With the three buttons of the navigation, the notice of a link to another website was drawn under them.
    @Test
    fun theNoticeOfALinkToAnotherWebsiteStaysAboveTheNavigationBar() {
        show(TestWikipedia())
        waitForText("Empezar por: Portada")
        composeRule.onNodeWithText("Buscar un artículo por su título").performTextInput("hipot")
        waitForText("Hipotermia")
        composeRule.onNodeWithText("Hipotermia").performClick()
        waitForText("Volver a la búsqueda")

        giveTheScreenANavigationBar()
        val webView =
            composeRule.activity.window.decorView
                .firstWebView()
        composeRule.runOnUiThread {
            shadowOf(webView).webViewClient.shouldOverrideUrlLoading(webView, requestFor("https://example.org"))
        }
        waitForText("Ese enlace lleva a internet y no se abre desde aquí.")

        val notice = composeRule.onNodeWithText("Ese enlace lleva a internet", substring = true)
        val noticeBottom = notice.getBoundsInRoot().bottom
        val screenBottom = composeRule.onRoot().getBoundsInRoot().bottom
        assertTrue(noticeBottom <= screenBottom - NAVIGATION_BAR_HEIGHT)
    }

    @Test
    fun theStartListsTheTopicsWithHowManyArticlesEachHas() {
        show(TestWikipedia())
        waitForText("Temas")

        topicRow("Frío y calor", "2 artículos").assertIsDisplayed()
        topicRow("Agua", "2 artículos").assertIsDisplayed()
        topicRow("Química", "1 artículo").assertIsDisplayed()
        topicRow(ALL_ARTICLES, "5 artículos").assertIsDisplayed()
        composeRule.onAllNodesWithText("Electricidad", substring = true).assertCountEquals(0)
    }

    @Test
    fun aTopicListsItsArticlesAndGoesBackToTheTopics() {
        show(TestWikipedia())
        waitForText("Temas")

        scrollToText("Agua").performClick()
        waitForText("Deshidratación")
        composeRule.onNodeWithText("Agua potable").assertIsDisplayed()
        composeRule.onNodeWithText("Volver a los temas").performClick()

        scrollToText("Frío y calor").assertIsDisplayed()
    }

    @Test
    fun aPageOfTheIndexOpensAtItsBeginningAfterScrollingTheStart() {
        show(TestWikipedia())
        waitForText("Temas")

        scrollToText(ALL_ARTICLES).performClick()

        waitForText("Volver a los temas")
        composeRule.onNodeWithText("Volver a los temas").assertIsDisplayed()
    }

    @Test
    fun anArticleOpenedFromTheIndexGoesBackToItsPage() {
        show(TestWikipedia())
        waitForText("Temas")

        scrollToText(ALL_ARTICLES).performClick()
        waitForText("Ácido")
        scrollToText("Quemadura").performClick()
        waitForText("Volver a la lista de artículos")
        composeRule.onNodeWithText("Volver a la lista de artículos").performClick()

        waitForText("Todos los artículos, de la A a la Z")
        scrollToText("Ácido").assertIsDisplayed()
    }

    @Test
    fun anArticleOpenedFromATopicSaysItGoesBackToThatTopic() {
        show(TestWikipedia())
        waitForText("Temas")

        topicRow("Agua", "2 artículos").performClick()
        waitForText("Volver a los temas")
        scrollToText("Agua potable").performClick()

        waitForText("Volver a «Agua»")
    }

    @Test
    fun saysWhenTheWikipediaCannotBeOpened() {
        show(TestWikipedia(failure = IOException("no file")))

        waitForText("No se puede abrir la Wikipedia esencial de la app.")
        composeRule.onNodeWithText("no es una fuente oficial", substring = true).assertIsDisplayed()
    }

    private fun giveTheScreenANavigationBar() {
        val content = composeRule.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        val heightInPixels = (NAVIGATION_BAR_HEIGHT.value * content.resources.displayMetrics.density).roundToInt()
        val insets =
            WindowInsetsCompat
                .Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, heightInPixels))
                .build()
        composeRule.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(content, insets) }
        composeRule.waitForIdle()
    }

    private fun requestFor(url: String): WebResourceRequest =
        object : WebResourceRequest {
            override fun getUrl(): Uri = Uri.parse(url)

            override fun isForMainFrame() = true

            override fun isRedirect() = false

            override fun hasGesture() = true

            override fun getMethod() = "GET"

            override fun getRequestHeaders(): Map<String, String> = emptyMap()
        }

    private fun show(source: WikipediaSource) {
        val viewModel = WikipediaViewModel({ source }, Dispatchers.IO, SavedStateHandle())
        composeRule.setContent { WikipediaScreen(viewModel) }
    }

    // The start is a list that builds its lines as it scrolls.
    // A line of the index: the name of the topic and, below it, how many articles it has.
    private fun topicRow(
        name: String,
        articleCount: String,
    ): SemanticsNodeInteraction {
        val row = hasText(name) and hasText(articleCount)
        composeRule.onNode(hasScrollAction()).performScrollToNode(row)
        return composeRule.onNode(row)
    }

    private fun scrollToText(text: String): SemanticsNodeInteraction {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        return composeRule.onNodeWithText(text)
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(
            timeoutMillis = 5_000,
        ) { composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private companion object {
        const val ALL_ARTICLES = "Todos los artículos, de la A a la Z"
        const val LARGEST_FONT_SCALE_OF_ANDROID_10 = 1.3f
        const val LARGEST_FONT_SCALE = 2f
        const val MOST_OF_THE_HEIGHT = 0.8f
        val HEIGHT_ABOVE_THE_KEYBOARD_SIDEWAYS = 140.dp
        val NAVIGATION_BAR_HEIGHT = 48.dp
    }
}
