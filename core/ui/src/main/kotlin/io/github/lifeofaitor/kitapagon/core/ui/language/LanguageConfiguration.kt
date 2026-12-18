package io.github.lifeofaitor.kitapagon.core.ui.language

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import io.github.lifeofaitor.kitapagon.core.language.AppLanguage
import java.util.Locale

/**
 * The first language of the phone that the app has, or Spanish, the language of reserve, as the only one of a screen.
 *
 * Android chooses it well by itself until a web view opens: the web view adds its dozens of languages to those of the
 * app, so on a phone in French and Basque the next screen looked for French and went from Basque to Spanish. With the
 * language already chosen there is nothing left to choose.
 */
fun languageConfigurationOf(phoneLanguages: LocaleList): Configuration {
    val ofTheApp = AppLanguage.entries.map { it.tag }
    val chosen =
        (0 until phoneLanguages.size()).map(phoneLanguages::get).firstOrNull { it.language in ofTheApp }
            ?: Locale.forLanguageTag(AppLanguage.SPANISH.tag)
    return Configuration().apply {
        // Zero is "not set": any other value would replace the text size the person chose for the phone.
        fontScale = 0f
        setLocales(LocaleList(chosen))
    }
}

/** Where the notifications take their texts, so that they are in the same language as the screens. */
fun Context.inTheLanguageOfTheApp(): Context =
    createConfigurationContext(languageConfigurationOf(resources.configuration.locales))
