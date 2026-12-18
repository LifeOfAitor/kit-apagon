package io.github.lifeofaitor.kitapagon.core.language

import kotlin.test.Test
import kotlin.test.assertEquals

class AppLanguageTest {
    @Test
    fun everyLanguageIsFoundByItsTag() {
        AppLanguage.entries.forEach { language -> assertEquals(language, AppLanguage.ofTag(language.tag)) }
    }

    @Test
    fun anyOtherTagIsInSpanish() {
        listOf("", "fr", "EU", "eu-ES").forEach { tag -> assertEquals(AppLanguage.SPANISH, AppLanguage.ofTag(tag)) }
    }
}
