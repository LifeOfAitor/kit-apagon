package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.webkit.WebSettings
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import io.github.lifeofaitor.kitapagon.core.language.AppLanguage
import io.github.lifeofaitor.kitapagon.core.ui.language.currentLanguage

/**
 * An article of the archive in a web view that only receives what the archive holds (decision 0022). Back goes to
 * the previous article read here, and from the first one, back to the search. Turning the phone or the return of
 * the app after Android closed it keeps the articles read and where each one was left.
 */
@Composable
internal fun ArticleView(
    content: WikipediaContent,
    path: String,
    onExternalLink: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val missingPage = missingPageOf(stringResource(R.string.wikipedia_article_missing), currentLanguage())
    val textZoomPercent = (LocalDensity.current.fontScale * PERCENT).toInt()
    val reading = rememberSaveable(saver = ArticleReading.Saver) { ArticleReading() }
    var canGoBack by remember { mutableStateOf(false) }
    BackHandler { if (canGoBack) reading.goBack() else onClose() }
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                configureForOfflineReading(textZoomPercent)
                webViewClient =
                    WikipediaWebViewClient(content, missingPage, onExternalLink) { canGoBack = it.canGoBack() }
                reading.showIn(this, path)
                canGoBack = canGoBack()
            }
        },
        onRelease = { reading.release() },
        modifier = modifier,
    )
}

// Without JavaScript, files, storage, location or Safe Browsing, which would ask Google about each address: the
// articles work without them, and nothing the view does can leave the phone.
private fun WebView.configureForOfflineReading(textZoomPercent: Int) {
    settings.apply {
        javaScriptEnabled = false
        allowFileAccess = false
        allowContentAccess = false
        domStorageEnabled = false
        setGeolocationEnabled(false)
        safeBrowsingEnabled = false
        blockNetworkLoads = true
        cacheMode = WebSettings.LOAD_NO_CACHE
        builtInZoomControls = true
        displayZoomControls = false
        // The text follows the size the person chose for the phone.
        textZoom = textZoomPercent
    }
}

private fun missingPageOf(
    message: String,
    language: AppLanguage,
): String =
    "<!DOCTYPE html><html lang=\"${language.tag}\"><head><meta charset=\"utf-8\">" +
        "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"></head>" +
        "<body><p>$message</p></body></html>"

private const val PERCENT = 100
