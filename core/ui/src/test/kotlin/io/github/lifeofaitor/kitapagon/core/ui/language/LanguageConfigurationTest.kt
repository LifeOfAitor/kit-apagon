package io.github.lifeofaitor.kitapagon.core.ui.language

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.language.AppLanguage
import io.github.lifeofaitor.kitapagon.core.ui.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LanguageConfigurationTest {
    @Test
    fun theFirstLanguageOfThePhoneThatTheAppHasIsTheOnlyOne() {
        assertEquals("eu-ES", languageFor("fr-FR,eu-ES,es-ES"))
        assertEquals("es-MX", languageFor("en-US,es-MX,eu-ES"))
        assertEquals("eu-ES", languageFor("eu-ES"))
    }

    @Test
    fun withoutAnyOfThemItIsSpanish() = assertEquals("es", languageFor("fr-FR,de-DE"))

    @Test
    fun theTextSizeOfThePhoneIsLeftAlone() =
        assertEquals(0f, languageConfigurationOf(LocaleList.forLanguageTags("eu-ES")).fontScale)

    @Test
    fun theNotificationsTakeTheirTextsFromThatLanguage() {
        val phone = Configuration().apply { setLocales(LocaleList.forLanguageTags("fr-FR,eu-ES")) }
        val context = ApplicationProvider.getApplicationContext<Context>().createConfigurationContext(phone)

        assertEquals(AppLanguage.BASQUE.tag, context.inTheLanguageOfTheApp().getString(R.string.language_tag))
    }

    private fun languageFor(phoneLanguages: String): String =
        languageConfigurationOf(LocaleList.forLanguageTags(phoneLanguages)).locales.toLanguageTags()
}
