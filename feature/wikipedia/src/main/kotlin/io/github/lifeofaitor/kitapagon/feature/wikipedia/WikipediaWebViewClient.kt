package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream

/**
 * Gives the reading view only what the archive holds (decision 0022). Every request passes through here, so the
 * view never reaches the network, and a link to another website stays where it is.
 */
internal class WikipediaWebViewClient(
    private val content: WikipediaContent,
    private val missingPage: String,
    private val onExternalLink: () -> Unit,
    private val onHistoryChanged: (WebView) -> Unit,
) : WebViewClient() {
    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest,
    ): WebResourceResponse = responseFor(request.url.toString())

    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest,
    ): Boolean {
        val isInTheArchive = WikipediaAddresses.pathOf(request.url.toString()) != null
        if (!isInTheArchive) onExternalLink()
        return !isInTheArchive
    }

    override fun doUpdateVisitedHistory(
        view: WebView,
        url: String?,
        isReload: Boolean,
    ) = onHistoryChanged(view)

    fun responseFor(url: String): WebResourceResponse =
        when (val response = content.respond(url)) {
            is WikipediaResponse.Found -> {
                WebResourceResponse(
                    response.mimeType,
                    response.charset,
                    OK,
                    "OK",
                    emptyMap(),
                    ByteArrayInputStream(response.bytes),
                )
            }

            WikipediaResponse.Missing -> {
                answer(NOT_FOUND, "Not Found", "text/html", missingPage.toByteArray(Charsets.UTF_8))
            }

            WikipediaResponse.Refused -> {
                answer(FORBIDDEN, "Forbidden", "text/plain", ByteArray(0))
            }
        }

    private fun answer(
        status: Int,
        reason: String,
        mimeType: String,
        body: ByteArray,
    ) = WebResourceResponse(mimeType, UTF_8, status, reason, emptyMap(), ByteArrayInputStream(body))

    private companion object {
        const val OK = 200
        const val NOT_FOUND = 404
        const val FORBIDDEN = 403
        const val UTF_8 = "utf-8"
    }
}
