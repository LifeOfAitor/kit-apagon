package io.github.lifeofaitor.kitapagon.core.ui.language

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.language.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class CurrentLanguageTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "es")
    fun aPhoneInSpanishReadsTheAppInSpanish() = assertLanguageAndDate(AppLanguage.SPANISH, "2 de diciembre de 2026")

    @Test
    @Config(qualifiers = "eu")
    fun aPhoneInBasqueReadsTheAppInBasque() = assertLanguageAndDate(AppLanguage.BASQUE, "2026ko abenduaren 2a")

    // Spanish is the language of reserve (decision 0029).
    @Test
    @Config(qualifiers = "fr")
    fun aPhoneInALanguageTheAppDoesNotHaveReadsItInSpanish() =
        assertLanguageAndDate(AppLanguage.SPANISH, "2 de diciembre de 2026")

    private fun assertLanguageAndDate(
        expected: AppLanguage,
        expectedDate: String,
    ) {
        var language: AppLanguage? = null
        var date: String? = null
        composeRule.setContent {
            language = currentLanguage()
            date = longDateOf("2026-12-02")
        }

        composeRule.runOnIdle {
            assertEquals(expected, language)
            assertEquals(expectedDate, date)
        }
    }
}
