package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.view.children
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class ArticleViewTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val restoration = StateRestorationTester(composeRule)
    private val content = checkNotNull(openWikipedia(TestWikipedia())).ready.content

    @Test
    fun turningThePhoneKeepsTheArticlesReadAndTheOneBeingRead() {
        showHypothermia()
        follow("Agua_potable")

        restoration.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            assertEquals(WikipediaAddresses.of("Agua_potable"), webView().url)
            assertTrue(webView().canGoBack())
        }
    }

    @Test
    fun aHistoryTooLongToKeepStartsAgainFromTheFirstArticle() {
        showHypothermia()
        repeat(ARTICLES_BEYOND_THE_LIMIT) { number -> follow("Artículo_de_título_largo_".repeat(LONG_TITLE) + number) }

        restoration.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            assertEquals(WikipediaAddresses.of("Hipotermia"), webView().url)
            assertFalse(webView().canGoBack())
        }
    }

    private fun showHypothermia() {
        restoration.setContent { ArticleView(content, "Hipotermia", onExternalLink = {}, onClose = {}) }
        composeRule.runOnIdle { shadowOf(webView()).pushEntryToHistory(WikipediaAddresses.of("Hipotermia")) }
    }

    // Robolectric does not load pages, so the history a followed link leaves is written by hand.
    private fun follow(path: String) =
        composeRule.runOnIdle {
            webView().loadUrl(WikipediaAddresses.of(path))
            shadowOf(webView()).pushEntryToHistory(WikipediaAddresses.of(path))
        }

    private fun webView(): WebView = composeRule.activity.findViewById<View>(android.R.id.content).firstWebView()

    private fun View.firstWebView(): WebView =
        this as? WebView ?: (this as ViewGroup).children.firstNotNullOf { child ->
            (child as? WebView) ?: (child as? ViewGroup)?.let { runCatching { it.firstWebView() }.getOrNull() }
        }

    private companion object {
        // About 50 KB of addresses, more than the view keeps.
        const val ARTICLES_BEYOND_THE_LIMIT = 40
        const val LONG_TITLE = 25
    }
}
