package io.github.lifeofaitor.kitapagon.feature.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/** Keeps the screen from going off by itself while [isWanted], and lets it go as soon as it is not. */
@Composable
internal fun KeepTheScreenOn(isWanted: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, isWanted) {
        view.keepScreenOn = isWanted
        onDispose { view.keepScreenOn = false }
    }
}
