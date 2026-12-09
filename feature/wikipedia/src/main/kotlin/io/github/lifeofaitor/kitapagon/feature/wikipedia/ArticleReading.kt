package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.os.Bundle
import android.os.Parcel
import android.webkit.WebView
import androidx.compose.runtime.saveable.Saver

/**
 * The articles read in one web view and where each one was left. Android saves them when the phone turns or when
 * it closes the app to free memory, and the new view takes them back instead of starting again from the first one.
 */
internal class ArticleReading(
    private val saved: Bundle? = null,
) {
    private var view: WebView? = null

    fun showIn(
        view: WebView,
        path: String,
    ) {
        this.view = view
        if (saved?.let(view::restoreState) == null) view.loadUrl(WikipediaAddresses.of(path))
    }

    fun goBack() {
        view?.goBack()
    }

    fun release() {
        view?.destroy()
        view = null
    }

    // A long history is left out: what Android saves for the whole app has a limit, and going over it closes the app.
    private fun save(): Bundle? {
        val state = Bundle()
        val isSaved = view?.saveState(state) != null
        return state.takeIf { isSaved && it.sizeInBytes() <= MAXIMUM_SAVED_BYTES }
    }

    companion object {
        val Saver: Saver<ArticleReading, Bundle> = Saver(save = { it.save() }, restore = ::ArticleReading)
    }
}

private fun Bundle.sizeInBytes(): Int {
    val parcel = Parcel.obtain()
    return try {
        parcel.writeBundle(this)
        parcel.dataSize()
    } finally {
        parcel.recycle()
    }
}

// Android advises keeping the saved state of a screen under 50 KB; the rest of the app needs part of it.
private const val MAXIMUM_SAVED_BYTES = 32 * 1024
