package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.core.view.children

/** The first web view in this view or inside it, where Compose keeps the one of the reading view. */
internal fun View.firstWebView(): WebView =
    this as? WebView ?: (this as ViewGroup).children.firstNotNullOf { child ->
        (child as? WebView) ?: (child as? ViewGroup)?.let { runCatching { it.firstWebView() }.getOrNull() }
    }
