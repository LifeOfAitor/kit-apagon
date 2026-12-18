package io.github.lifeofaitor.kitapagon.core.ui.language

import android.os.LocaleList
import androidx.test.ext.junit.runners.AndroidJUnit4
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

    private fun languageFor(phoneLanguages: String): String =
        languageConfigurationOf(LocaleList.forLanguageTags(phoneLanguages)).locales.toLanguageTags()
}
