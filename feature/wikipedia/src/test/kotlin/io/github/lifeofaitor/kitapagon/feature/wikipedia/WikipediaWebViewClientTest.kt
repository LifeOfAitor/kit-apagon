package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.zim.FileZimSource
import io.github.lifeofaitor.kitapagon.core.zim.TestArchives
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WikipediaWebViewClientTest {
    private val archive = ZimArchive.open(FileZimSource(TestArchives.file), ZstdJniDecompressor)
    private var externalLinks = 0
    private val client = WikipediaWebViewClient(WikipediaContent(archive), "No está", { externalLinks++ }) { }
    private val view = WebView(ApplicationProvider.getApplicationContext<Context>())

    @After
    fun close() = archive.close()

    @Test
    fun answersEveryRequestOfTheArchiveWithItsEntry() {
        val response = client.shouldInterceptRequest(view, request(WikipediaAddresses.of("Hipotermia")))

        assertEquals(200, response.statusCode)
        assertEquals("text/html", response.mimeType)
        assertEquals("utf-8", response.encoding)
        assertTrue(
            response.data
                .readBytes()
                .toString(Charsets.UTF_8)
                .contains("<h1>Hipotermia</h1>"),
        )
    }

    @Test
    fun aMissingArticleGetsAPageThatSaysSo() {
        val response = client.shouldInterceptRequest(view, request(WikipediaAddresses.of("Pan")))

        assertEquals(404, response.statusCode)
        assertEquals("No está", response.data.readBytes().toString(Charsets.UTF_8))
    }

    @Test
    fun anyOtherRequestGetsNothingInsteadOfGoingToTheNetwork() {
        val response = client.shouldInterceptRequest(view, request("https://es.wikipedia.org/static/logo.png"))

        assertEquals(403, response.statusCode)
        assertEquals(0, response.data.readBytes().size)
    }

    @Test
    fun aLinkToAnotherWebsiteStaysWhereItIsAndIsReported() {
        assertTrue(client.shouldOverrideUrlLoading(view, request("https://es.wikipedia.org/wiki/Hipotermia")))
        assertEquals(1, externalLinks)

        assertFalse(client.shouldOverrideUrlLoading(view, request(WikipediaAddresses.of("Agua_potable"))))
        assertEquals(1, externalLinks)
    }

    private fun request(url: String): WebResourceRequest =
        object : WebResourceRequest {
            override fun getUrl(): Uri = Uri.parse(url)

            override fun isForMainFrame() = true

            override fun isRedirect() = false

            override fun hasGesture() = true

            override fun getMethod() = "GET"

            override fun getRequestHeaders(): Map<String, String> = emptyMap()
        }
}
