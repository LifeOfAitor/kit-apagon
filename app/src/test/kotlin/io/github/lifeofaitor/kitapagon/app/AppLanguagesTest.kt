package io.github.lifeofaitor.kitapagon.app

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.language.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/** The languages Android sees in the app are those of the app and no other (decision 0029). */
@RunWith(AndroidJUnit4::class)
class AppLanguagesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val languages = AppLanguage.entries.map { it.tag }

    @Test
    fun androidOffersTheLanguagesOfTheAppInItsSettings() {
        val offered = mutableListOf<String>()
        context.resources.getXml(R.xml.locales_config).use { parser ->
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.name == "locale") {
                    offered += parser.getAttributeValue(ANDROID_NAMESPACE, "name")
                }
            }
        }

        assertEquals(languages, offered)
    }

    // The libraries bring dozens of languages: the French of one of them would win and the app would be in Spanish.
    // Only on the target version, because the Android 8 of Robolectric looks at the first language of the phone alone.
    @Test
    @Config(sdk = [36])
    fun aPhoneInFrenchAndThenBasqueReadsTheAppInBasque() {
        assertEquals("Honi buruz", titleOfAboutWith("fr-FR,eu-ES"))
    }

    @Test
    fun aPhoneWithoutTheLanguagesOfTheAppReadsItInSpanish() {
        assertEquals("Acerca de", titleOfAboutWith("fr-FR,de-DE"))
    }

    private fun titleOfAboutWith(languagesOfThePhone: String): String {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocales(LocaleList.forLanguageTags(languagesOfThePhone))
        return context.createConfigurationContext(configuration).getString(R.string.about_title)
    }

    private companion object {
        const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
    }
}
