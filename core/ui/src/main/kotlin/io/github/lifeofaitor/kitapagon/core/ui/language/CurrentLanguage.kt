package io.github.lifeofaitor.kitapagon.core.ui.language

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.language.AppLanguage
import io.github.lifeofaitor.kitapagon.core.ui.R

/**
 * The language of the texts on the screen. Android chooses the file of texts and the file says its own language, so
 * the dates and the documents can never be in another one (decision 0029).
 */
@Composable
@ReadOnlyComposable
fun currentLanguage(): AppLanguage = AppLanguage.ofTag(stringResource(R.string.language_tag))

/** A date such as 2026-12-02 as people read it on the screen; null for a value that is not a date. */
@Composable
@ReadOnlyComposable
fun longDateOf(isoDate: String): String? =
    io.github.lifeofaitor.kitapagon.core.language
        .longDateOf(isoDate, currentLanguage())
